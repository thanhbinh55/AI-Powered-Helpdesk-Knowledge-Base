import { useCallback, useEffect, useState } from 'react';
import { UserProfileDto } from './types/api';
import { aiWorkflowApi } from './services/aiWorkflowApi';
import { identityApi } from './services/identityApi';
import { ticketApi } from './services/ticketApi';
import { StaffTicketSelection, useLoad } from './features/ticket/ticketView';
import { Navbar, Sidebar, NavTab } from './components/layout';
import { TicketQueue, TicketWorkspace } from './features/ticket';
import { KnowledgeBaseView } from './features/knowledge';
import { CustomerPortal } from './features/customer';
import { AdminUserView } from './features/admin';
import { LoginView, RegisterView, ProfileView } from './features/identity';
import './components/layout/shell.css';

type AuthScreen = 'LOGIN' | 'REGISTER' | 'WORKSPACE';

export function App() {
  const [authScreen, setAuthScreen] = useState<AuthScreen>('LOGIN');
  const [authUser, setAuthUser] = useState<UserProfileDto | null>(null);
  const [registeredNotice, setRegisteredNotice] = useState<string | null>(null);
  const [showProfile, setShowProfile] = useState(false);

  const [activeTab, setActiveTab] = useState<NavTab>('QUEUE');
  const [isQueueCollapsed, setIsQueueCollapsed] = useState(false);
  const [selection, setSelection] = useState<(StaffTicketSelection & { opened: number }) | null>(null);
  const [ticketRevision, setTicketRevision] = useState(0);
  const [customerPortalVisit, setCustomerPortalVisit] = useState(0);
  const collapseQueue = useCallback(() => setIsQueueCollapsed(true), []);

  // Silent session restore on F5/reload using HttpOnly Refresh Cookie
  useEffect(() => {
    let mounted = true;
    identityApi
      .refresh()
      .then((res) => {
        if (mounted && res?.user) {
          setAuthUser(res.user);
          setAuthScreen('WORKSPACE');
          setActiveTab(res.user.role === 'ADMIN' ? 'ADMIN_USERS' : 'QUEUE');
        }
      })
      .catch(() => {
        // No active refresh cookie; stay on Login screen
      });
    return () => {
      mounted = false;
    };
  }, []);

  const role = authUser?.role;

  const handleLoginSuccess = (user: UserProfileDto) => {
    setAuthUser(user);
    setShowProfile(false);
    setRegisteredNotice(null);
    setSelection(null);
    setIsQueueCollapsed(false);
    setAuthScreen('WORKSPACE');
    setActiveTab(user.role === 'ADMIN' ? 'ADMIN_USERS' : 'QUEUE');
  };

  const handleLogout = async () => {
    await identityApi.logout().catch(() => undefined);
    setAuthUser(null);
    setShowProfile(false);
    setSelection(null);
    setIsQueueCollapsed(false);
    setAuthScreen('LOGIN');
  };

  const handleSelectTab = (newTab: NavTab) => {
    setShowProfile(false);
    if (showProfile && newTab === activeTab) return;
    if (newTab === activeTab && isQueueCollapsed) {
      setIsQueueCollapsed(false);
      return;
    }
    setActiveTab(newTab);
    setIsQueueCollapsed(false);
    if (newTab !== activeTab) setSelection(null);
  };

  const handleSendMessage = async (
    ticketId: string,
    content: string,
    isInternal = false,
    suggestionId?: string
  ) => {
    if (!isInternal && suggestionId) {
      await aiWorkflowApi.applySuggestionAndSendReply(ticketId, suggestionId, content);
    } else {
      await ticketApi.postMessage(ticketId, {
        body: content,
        visibility: isInternal ? 'INTERNAL' : 'PUBLIC',
      });
    }
  };

  const counts = useLoad(
    useCallback(async () => {
      if (!role || role === 'CUSTOMER') return;
      const [open, assigned] = await Promise.all([
        ticketApi.listTickets({ status: 'OPEN', size: 1 }),
        role === 'AGENT' ? ticketApi.listTickets({ assignedTo: 'me', size: 1 }) : undefined,
      ]);
      return { open: open.page.totalElements, assigned: assigned?.page.totalElements };
    }, [role, activeTab, ticketRevision])
  );

  if (authScreen === 'LOGIN') {
    return (
      <LoginView
        onLoginSuccess={handleLoginSuccess}
        onNavigateRegister={() => {
          setRegisteredNotice(null);
          setAuthScreen('REGISTER');
        }}
        registeredNotice={registeredNotice}
      />
    );
  }

  if (authScreen === 'REGISTER') {
    return (
      <RegisterView
        onRegisterSuccess={(email) => {
          setRegisteredNotice(`Tạo tài khoản thành công cho ${email}. Vui lòng đăng nhập.`);
          setAuthScreen('LOGIN');
        }}
        onNavigateLogin={() => setAuthScreen('LOGIN')}
      />
    );
  }

  if (!authUser) return null;
  const customer = authUser.role === 'CUSTOMER';

  return (
    <div className={customer ? 'shell' : 'shell shell-staff'}>
      {customer ? (
        <Navbar
          user={authUser}
          showProfile={showProfile}
          onOpenRequests={() => {
            if (!showProfile) setCustomerPortalVisit((visit) => visit + 1);
            setShowProfile(false);
          }}
          onOpenProfile={() => setShowProfile(true)}
          onLogout={handleLogout}
        />
      ) : (
        <Sidebar
          user={authUser}
          currentTab={showProfile ? null : activeTab}
          onSelectTab={handleSelectTab}
          openTicketCount={counts.data?.open ?? 0}
          assignedTicketCount={counts.data?.assigned ?? 0}
          onOpenProfile={() => setShowProfile(true)}
          onLogout={handleLogout}
        />
      )}

      <div className="shell-content" hidden={showProfile} key={authUser.id}>
        {customer ? (
          <CustomerPortal key={customerPortalVisit} onSendMessage={handleSendMessage} />
        ) : (
          <>
            {(activeTab === 'QUEUE' || activeTab === 'MY_TICKETS') && (
              <>
                <TicketQueue
                  key={authUser.role + activeTab}
                  mine={activeTab === 'MY_TICKETS'}
                  selectedId={selection?.id}
                  revision={ticketRevision}
                  onSelect={(ticket) =>
                    setSelection((previous) => ({ ...ticket, opened: (previous?.opened ?? 0) + 1 }))
                  }
                  isCollapsed={isQueueCollapsed}
                  onToggleCollapse={() => setIsQueueCollapsed((value) => !value)}
                />
                {selection && (
                  <TicketWorkspace
                    key={selection.opened}
                    selection={selection}
                    onCollapseQueue={collapseQueue}
                    onSendMessage={handleSendMessage}
                    onChange={(claimed) => {
                      if (claimed) {
                        setActiveTab('MY_TICKETS');
                        setIsQueueCollapsed(false);
                      }
                      setTicketRevision((value) => value + 1);
                    }}
                    onBack={() => {
                      setSelection(null);
                      setIsQueueCollapsed(false);
                    }}
                  />
                )}
              </>
            )}

            {activeTab === 'KNOWLEDGE_BASE' && (
              <KnowledgeBaseView
                key={authUser.id}
                role={authUser.role}
              />
            )}

            {activeTab === 'ADMIN_USERS' && (
              <div className="shell-fitted-view">
                <AdminUserView
                  users={[]}
                  onToggleUserActive={() => undefined}
                  onCreateAgent={() => undefined}
                  isLiveAuth
                />
              </div>
            )}
          </>
        )}
      </div>
      {showProfile && (
        <div className="shell-content shell-fitted-view">
          <ProfileView
            user={authUser}
            onUserUpdated={setAuthUser}
            onLogout={handleLogout}
            onBack={() => setShowProfile(false)}
          />
        </div>
      )}
    </div>
  );
}

export default App;
