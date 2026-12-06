import { useCallback, useEffect, useState } from 'react';
import { UserRole, KnowledgeDocument, User } from './types';
import { UserProfileDto } from './types/api';
import { currentUserMock, mockKnowledgeDocuments, mockUsers } from './mock/data';
import { aiWorkflowApi } from './services/aiWorkflowApi';
import { identityApi } from './services/identityApi';
import { ticketApi } from './services/ticketApi';
import { StaffTicketSelection, useLoad } from './features/ticket/ticketView';
import { Navbar, Sidebar, NavTab } from './components/layout';
import { TicketQueue, TicketWorkspace } from './features/ticket';
import { KnowledgeBaseView } from './features/knowledge';
import { CustomerPortal } from './features/customer';
import { AdminUserView } from './features/admin';
import { AIInsightsView } from './features/analytics';
import { LoginView, RegisterView, ProfileView } from './features/identity';

type AuthScreen = 'LOGIN' | 'REGISTER' | 'WORKSPACE';

export function App() {
  const [authScreen, setAuthScreen] = useState<AuthScreen>('LOGIN');
  const [authUser, setAuthUser] = useState<UserProfileDto | null>(null);
  const [registeredNotice, setRegisteredNotice] = useState<string | null>(null);
  const [showProfile, setShowProfile] = useState(false);

  const [demoRole, setDemoRole] = useState<UserRole>('AGENT');
  const [activeTab, setActiveTab] = useState<NavTab>('QUEUE');
  const [isSidebarOpen, setIsSidebarOpen] = useState(true);
  const [isQueueCollapsed, setIsQueueCollapsed] = useState(false);
  const [selection, setSelection] = useState<(StaffTicketSelection & { opened: number }) | null>(null);
  const [ticketRevision, setTicketRevision] = useState(0);
  const [documents, setDocuments] = useState<KnowledgeDocument[]>(mockKnowledgeDocuments);
  const [users, setUsers] = useState<User[]>(mockUsers);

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

  const role: UserRole = authUser?.role || demoRole;
  const isLiveAuth = !!authUser;

  const activeDisplayUser: User = authUser
    ? {
        id: authUser.id,
        name: authUser.fullName,
        email: authUser.email,
        role: authUser.role,
        active: authUser.enabled,
      }
    : currentUserMock;

  const handleLoginSuccess = (user: UserProfileDto) => {
    setAuthUser(user);
    setShowProfile(false);
    setRegisteredNotice(null);
    setSelection(null);
    setAuthScreen('WORKSPACE');
    setActiveTab(user.role === 'ADMIN' ? 'ADMIN_USERS' : 'QUEUE');
  };

  const handleLogout = async () => {
    await identityApi.logout().catch(() => undefined);
    setAuthUser(null);
    setShowProfile(false);
    setSelection(null);
    setAuthScreen('LOGIN');
  };

  const handleSelectTab = (newTab: NavTab) => {
    setShowProfile(false);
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
      if (authScreen !== 'WORKSPACE' || !isLiveAuth || role === 'CUSTOMER') return;
      const [open, assigned] = await Promise.all([
        ticketApi.listTickets({ status: 'OPEN', size: 1 }),
        ticketApi.listTickets({ assignedTo: 'me', size: 1 }),
      ]);
      return { open: open.page.totalElements, assigned: assigned.page.totalElements };
    }, [authScreen, isLiveAuth, role, activeTab, ticketRevision])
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

  // Handlers for Knowledge Base (until SCRUM-37 is merged)
  const handleUploadDocument = (title: string, category: string, filename: string) => {
    const newDoc: KnowledgeDocument = {
      id: `doc-${Date.now()}`,
      title,
      filename,
      fileSize: '1.2 MB',
      status: 'PROCESSING',
      chunkCount: 16,
      isPublished: false,
      uploadedAt: new Date().toISOString(),
      category,
      summary: 'Đang trích xuất chunks và tính toán vector embeddings...',
    };

    setDocuments((prev) => [newDoc, ...prev]);

    setTimeout(() => {
      setDocuments((prev) =>
        prev.map((d) => (d.id === newDoc.id ? { ...d, status: 'READY', isPublished: true } : d))
      );
    }, 2500);
  };

  const handleTogglePublish = (id: string) => {
    setDocuments((prev) => prev.map((d) => (d.id === id ? { ...d, isPublished: !d.isPublished } : d)));
  };

  const handleArchiveDocument = (id: string) => {
    setDocuments((prev) =>
      prev.map((d) => (d.id === id ? { ...d, status: 'ARCHIVED', isPublished: false } : d))
    );
  };

  const handleToggleUserActive = (userId: string) => {
    setUsers((prev) => prev.map((u) => (u.id === userId ? { ...u, active: !u.active } : u)));
  };

  const handleCreateAgent = (name: string, email: string, newRole: UserRole) => {
    const newUser: User = {
      id: `usr-${Date.now()}`,
      name,
      email,
      role: newRole,
      avatar: 'https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=100',
      active: true,
    };
    setUsers((prev) => [...prev, newUser]);
  };

  const profileDto: UserProfileDto = authUser || {
    id: activeDisplayUser.id,
    email: activeDisplayUser.email,
    fullName: activeDisplayUser.name,
    role,
    enabled: true,
    createdAt: new Date().toISOString(),
  };

  return (
    <div className="min-h-screen flex flex-col bg-[#f5f7fc] font-sans">
      <Navbar
        currentRole={role}
        onRoleChange={(newRole) => {
          setShowProfile(false);
          setDemoRole(newRole);
          setSelection(null);
          if (newRole === 'CUSTOMER') {
            handleSelectTab('MY_TICKETS');
          } else {
            handleSelectTab('QUEUE');
          }
        }}
        currentUser={activeDisplayUser}
        isSidebarOpen={isSidebarOpen}
        onToggleSidebar={() => setIsSidebarOpen(!isSidebarOpen)}
        onOpenProfile={() => setShowProfile((prev) => !prev)}
        onLogout={handleLogout}
        isLiveAuth={isLiveAuth}
      />

      <div className="flex-1 flex overflow-hidden">
        {showProfile ? (
          <ProfileView
            user={profileDto}
            onUserUpdated={(updated) => setAuthUser(updated)}
            onLogout={handleLogout}
            isDemoMode={!isLiveAuth}
          />
        ) : role === 'CUSTOMER' ? (
          <CustomerPortal onSendMessage={handleSendMessage} />
        ) : (
          <>
            <Sidebar
              currentTab={activeTab}
              onSelectTab={handleSelectTab}
              role={role}
              openTicketCount={counts.data?.open ?? 0}
              assignedTicketCount={counts.data?.assigned ?? 0}
              isOpen={isSidebarOpen}
            />

            {(activeTab === 'QUEUE' || activeTab === 'MY_TICKETS') && (
              <>
                <TicketQueue
                  key={role + activeTab}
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
                    onSendMessage={handleSendMessage}
                    onChange={() => setTicketRevision((value) => value + 1)}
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
                documents={documents}
                onUploadDocument={handleUploadDocument}
                onTogglePublish={handleTogglePublish}
                onArchiveDocument={handleArchiveDocument}
              />
            )}

            {activeTab === 'AI_INSIGHTS' && <AIInsightsView />}

            {activeTab === 'ADMIN_USERS' && (
              <AdminUserView
                users={users}
                onToggleUserActive={handleToggleUserActive}
                onCreateAgent={handleCreateAgent}
                isLiveAuth={isLiveAuth}
              />
            )}

            {activeTab === 'SETTINGS' && (
              <div className="flex-1 bg-white p-8 text-left space-y-4">
                <h1 className="text-lg font-bold text-slate-900">Cấu hình hệ thống Helpdesk & KB</h1>
                <p className="text-xs text-slate-500">
                  Cấu hình các tham số Spring AI, Flyway DB connection, pgvector similarity threshold (0.72), JWT expiration (900s).
                </p>
                <div className="p-4 bg-slate-50 border border-slate-200 rounded-xl space-y-2 text-xs font-mono">
                  <p>AI_MODE=live|mock</p>
                  <p>PGVECTOR_INDEX_DIMENSIONS=768</p>
                  <p>SECURITY_JWT_ACCESS_TOKEN_VALIDITY_SECONDS=900</p>
                  <p>SECURITY_JWT_REFRESH_TOKEN_VALIDITY_SECONDS=604800</p>
                </div>
              </div>
            )}
          </>
        )}
      </div>
    </div>
  );
}

export default App;
