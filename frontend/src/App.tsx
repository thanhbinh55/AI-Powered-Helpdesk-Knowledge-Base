import { useCallback, useEffect, useLayoutEffect, useRef, useState } from 'react';
import { ArticleDraft, UserProfileDto } from './types/api';
import { useHistoryState } from './lib/useHistoryState';
import { aiWorkflowApi } from './services/aiWorkflowApi';
import { identityApi } from './services/identityApi';
import { setSessionEndedHandler } from './lib/apiClient';
import { ticketApi } from './services/ticketApi';
import { clearReplyDraftAccess, setReplyDraftAccount } from './features/ticket/replyDrafts';
import { StaffTicketSelection, useLoad } from './features/ticket/ticketView';
import { Navbar, Sidebar, NavTab } from './components/layout';
import { TicketQueue, TicketWorkspace } from './features/ticket';
import { clearArticleDrafts, KnowledgeBaseView } from './features/knowledge';
import { QaView } from './features/qa';
import { CustomerPortal, PortalView } from './features/customer';
import { AdminAnalyticsView, AdminUserView } from './features/admin';
import { LoginView, RegisterView, ProfileView } from './features/identity';
import { EmailActionView, readEmailAction } from './features/identity/EmailActionView';
import type { EmailAction } from './features/identity/EmailActionView';
import './components/layout/shell.css';

const pendingLogout = 'clarune-pending-logout';
const logoutFailed = 'Chưa thể đăng xuất khỏi máy chủ. Tải lại trang để thử đăng xuất lại.';

// Blocked Web Storage throws on every access; sign-in and sign-out must still work without the flag.
// shortcut: without storage a failed logout is not retried after reload; needs a server-side retry if that matters.
function hasPendingLogout() {
  try {
    return localStorage.getItem(pendingLogout) !== null;
  } catch {
    return false;
  }
}

function setPendingLogout(pending: boolean) {
  try {
    if (pending) localStorage.setItem(pendingLogout, '1');
    else localStorage.removeItem(pendingLogout);
  } catch {
    // Storage is blocked.
  }
}

async function finishLogout() {
  await identityApi.logout();
  setPendingLogout(false);
}

type AuthScreen = 'RESTORING' | 'LOGIN' | 'REGISTER' | 'WORKSPACE';

type Navigation = {
  /** A history entry left by another account is ignored. */
  userId?: string;
  tab: NavTab;
  profile: boolean;
  selection: StaffTicketSelection | null;
  portal: PortalView;
  /** Opens the article editor with text taken from a ticket. */
  draft?: ArticleDraft;
};

const startAt = (user: UserProfileDto | null): Navigation => ({
  userId: user?.id,
  tab: user?.role === 'ADMIN' ? 'ADMIN_USERS' : 'QUEUE',
  profile: false,
  selection: null,
  portal: { screen: 'list' },
});

export function App() {
  const [emailAction, setEmailAction] = useState<EmailAction | null>(readEmailAction);
  const openedEmailLink = useRef(Boolean(emailAction));
  const [authScreen, setAuthScreen] = useState<AuthScreen>('RESTORING');
  const [authUser, setAuthUser] = useState<UserProfileDto | null>(null);
  const [passwordChangedEmail, setPasswordChangedEmail] = useState('');
  const [registrationDraft, setRegistrationDraft] = useState({ email: '', fullName: '' });
  const [sessionNotice, setSessionNotice] = useState<string>();

  const [stored, navigate] = useHistoryState<Navigation | null>('app', null, true);
  const adminTab = stored?.tab === 'ADMIN_USERS' || stored?.tab === 'ADMIN_ANALYTICS';
  const nav = stored && stored.userId === authUser?.id && (!adminTab || authUser?.role === 'ADMIN')
    ? stored : startAt(authUser);
  const { tab: activeTab, profile: showProfile, selection } = nav;
  const go = (change: Partial<Navigation>, replace = false) => navigate({ ...nav, ...change }, replace);
  const shell = useRef<HTMLDivElement>(null);
  const customerScreen = JSON.stringify([showProfile, activeTab, nav.portal]);
  // Customer screens share one scroller; Hỏi đáp restores its own position.
  useLayoutEffect(() => {
    if (showProfile || activeTab !== 'QA') shell.current?.scrollTo(0, 0);
  }, [customerScreen]);
  const [isQueueCollapsed, setIsQueueCollapsed] = useState(false);
  const [opening, setOpening] = useState({ count: 0, assign: false });
  const [queueNotice, setQueueNotice] = useState<string>();
  const [ticketRevision, setTicketRevision] = useState(0);
  const [qaVisit, setQaVisit] = useState(0);
  const collapseQueue = useCallback(() => setIsQueueCollapsed(true), []);
  const ticketTrigger = useRef<HTMLButtonElement>();
  const wasTicketOpen = useRef(false);
  useLayoutEffect(() => {
    const returning = wasTicketOpen.current && !selection;
    wasTicketOpen.current = !!selection;
    if (!returning || showProfile || queueNotice || document.activeElement !== document.body) return;
    const queue = shell.current?.querySelector('.tk-queue');
    const trigger = ticketTrigger.current;
    const target = trigger && queue?.contains(trigger) && !trigger.disabled
      ? trigger : queue?.querySelector<HTMLInputElement>('input[type=search]') ?? queue?.querySelector('h1');
    // The queue keeps its own scroll position when the detail closes.
    target?.focus({ preventScroll: true });
  }, [selection, showProfile, queueNotice]);

  // Runs after the editor's unmount flush, so logging out or a failed restore leaves no article text behind.
  useEffect(() => {
    if (authScreen === 'LOGIN') clearArticleDrafts();
  }, [authScreen]);

  // Silent session restore on F5/reload using HttpOnly Refresh Cookie
  useEffect(() => {
    let mounted = true;
    if (openedEmailLink.current) {
      window.history.replaceState(window.history.state, '', window.location.pathname + window.location.search);
      setAuthScreen('LOGIN');
      return;
    }
    if (hasPendingLogout()) {
      void finishLogout().catch(() => {
        if (mounted) setSessionNotice(logoutFailed);
      }).finally(() => {
        if (mounted) setAuthScreen('LOGIN');
      });
      return () => { mounted = false; };
    }
    identityApi
      .refresh()
      .then((res) => {
        if (mounted && res?.user) {
          setReplyDraftAccount(res.user.id);
          setAuthUser(res.user);
          setAuthScreen('WORKSPACE');
        } else if (mounted) {
          setAuthScreen('LOGIN');
        }
      })
      .catch(() => {
        // No active refresh cookie
        if (mounted) setAuthScreen('LOGIN');
      });
    return () => {
      mounted = false;
    };
  }, []);

  const role = authUser?.role;

  const handleLoginSuccess = (user: UserProfileDto) => {
    setPendingLogout(false);
    setReplyDraftAccount(user.id);
    setSessionNotice(undefined);
    setQueueNotice(undefined);
    setAuthUser(user);
    setPasswordChangedEmail('');
    navigate(startAt(user), true);
    setIsQueueCollapsed(false);
    setAuthScreen('WORKSPACE');
  };

  const handleLogout = async () => {
    setPendingLogout(true);
    try {
      await finishLogout();
    } catch {
      setSessionNotice(logoutFailed);
    } finally {
      setReplyDraftAccount();
      setAuthUser(null);
      navigate(null, true);
      setIsQueueCollapsed(false);
      setAuthScreen('LOGIN');
    }
  };

  useEffect(() => {
    setSessionEndedHandler(reason => {
      // An expired session keeps its drafts, so reloading must still warn; a disabled account cannot recover them.
      if (reason === 'DISABLED') clearReplyDraftAccess();
      setSessionNotice(reason === 'DISABLED' ? 'Tài khoản đã bị vô hiệu hóa. Vui lòng liên hệ Quản trị viên.'
        : 'Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.');
      setAuthUser(null);
      navigate(null, true);
      setIsQueueCollapsed(false);
      // The login form waits for logout: a late response would clear the next session's token and cookie.
      setAuthScreen('RESTORING');
      void identityApi.logout().catch(() => undefined).then(() => setAuthScreen('LOGIN'));
    });
    return () => setSessionEndedHandler(null);
  });

  const handleSelectTab = (newTab: NavTab) => {
    setQueueNotice(undefined);
    if (newTab !== activeTab) go({ tab: newTab, profile: false, selection: null, draft: undefined });
    else if (showProfile) return go({ profile: false });
    setIsQueueCollapsed(false);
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
      const [open, ...assigned] = await Promise.all([
        ticketApi.listTickets({ status: 'OPEN', size: 1 }),
        ...(role === 'AGENT' ? [
          ticketApi.listTickets({ status: 'IN_PROGRESS', assignedTo: 'me', size: 1 }),
          ticketApi.listTickets({ status: 'WAITING_CUSTOMER', assignedTo: 'me', size: 1 }),
        ] : []),
      ]);
      return { open: open.page.totalElements, assigned: assigned.reduce((total, result) => total + result.page.totalElements, 0) };
    }, [role, activeTab, ticketRevision]),
    true
  );

  if (emailAction) return <EmailActionView key={emailAction.mode} action={emailAction} onLogin={() => {
    setEmailAction(null);
    setAuthScreen('LOGIN');
  }} onEditEmail={emailAction.mode === 'resend-verification' ? () => {
    setEmailAction(null);
    setAuthScreen('REGISTER');
  } : undefined} />;

  if (authScreen === 'RESTORING') return <div className="min-h-screen bg-[#1d3fa8]" role="status" aria-label="Đang mở Clarune" />;

  if (authScreen === 'LOGIN') {
    return (
      <LoginView
        onLoginSuccess={handleLoginSuccess}
        notice={sessionNotice}
        onForgotPassword={() => setEmailAction({ mode: 'forgot-password' })}
        onNavigateRegister={() => {
          setSessionNotice(undefined);
          setPasswordChangedEmail('');
          setRegistrationDraft({ email: '', fullName: '' });
          setAuthScreen('REGISTER');
        }}
        passwordChangedEmail={passwordChangedEmail}
      />
    );
  }

  if (authScreen === 'REGISTER') {
    return (
      <RegisterView
        initialEmail={registrationDraft.email}
        initialFullName={registrationDraft.fullName}
        onRegisterSuccess={(email, fullName, retryAfterSeconds) => {
          setRegistrationDraft({ email, fullName });
          setEmailAction({ mode: 'resend-verification', email, retryAfterSeconds });
          setAuthScreen('LOGIN');
        }}
        onNavigateLogin={() => setAuthScreen('LOGIN')}
      />
    );
  }

  if (!authUser) return null;
  const customer = authUser.role === 'CUSTOMER';

  return (
    <div ref={shell} className={customer ? 'shell' : 'shell shell-staff'}>
      {customer ? (
        <Navbar
          user={authUser}
          current={showProfile ? 'PROFILE' : activeTab === 'QA' ? 'QA' : 'REQUESTS'}
          onOpenRequests={() => go(showProfile && activeTab !== 'QA' ? { profile: false }
            : { tab: 'QUEUE', profile: false, portal: { screen: 'list' } })}
          onOpenQa={() => {
            go({ tab: 'QA', profile: false });
            setQaVisit((value) => value + 1);
          }}
          onOpenProfile={() => showProfile || go({ profile: true })}
          onLogout={handleLogout}
        />
      ) : (
        <Sidebar
          user={authUser}
          currentTab={showProfile ? null : activeTab}
          onSelectTab={handleSelectTab}
          openTicketCount={counts.data?.open ?? 0}
          assignedTicketCount={counts.data?.assigned ?? 0}
          onOpenProfile={() => showProfile || go({ profile: true })}
          onLogout={handleLogout}
        />
      )}

      <div className="shell-content" hidden={showProfile} key={authUser.id}>
        {activeTab === 'QA' ? (
          <QaView key={qaVisit} onCreateTicket={customer ? (subject) => go({ tab: 'QUEUE', portal: { screen: 'create', subject } }) : undefined} />
        ) : customer ? (
          <CustomerPortal
            view={nav.portal}
            visible={!showProfile}
            onNavigate={(portal, replace) => go({ portal }, replace)}
            onSendMessage={handleSendMessage} />
        ) : (
          <>
            {(activeTab === 'QUEUE' || activeTab === 'MY_TICKETS') && (
              <>
                <TicketQueue
                  key={authUser.role + activeTab}
                  mine={activeTab === 'MY_TICKETS'}
                  selectedId={selection?.id}
                  revision={ticketRevision}
                  notice={queueNotice}
                  onSelect={({ openAssignment, ...ticket }, trigger) => {
                    ticketTrigger.current = trigger;
                    setQueueNotice(undefined);
                    setOpening(({ count }) => ({ count: count + 1, assign: !!openAssignment }));
                    go({ selection: ticket }, ticket.id === selection?.id);
                  }}
                  isCollapsed={!!selection && isQueueCollapsed}
                  onToggleCollapse={() => setIsQueueCollapsed((value) => !value)}
                />
                {selection && (
                  <TicketWorkspace
                    key={selection.id + opening.count}
                    selection={{ ...selection, openAssignment: opening.assign }}
                    onCollapseQueue={collapseQueue}
                    onSendMessage={handleSendMessage}
                    onChange={(claimed) => {
                      if (claimed) {
                        go({ tab: 'MY_TICKETS' }, true);
                        setIsQueueCollapsed(false);
                      }
                      setTicketRevision((value) => value + 1);
                    }}
                    onComposeArticle={(draft) => go({ tab: 'KNOWLEDGE_BASE', selection: null, draft })}
                    onAccessLost={() => {
                      setQueueNotice('Bạn không còn quyền truy cập phiếu này.');
                      go({ selection: null }, true);
                      setIsQueueCollapsed(false);
                      setTicketRevision(value => value + 1);
                    }}
                    onBack={() => {
                      go({ selection: null });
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
                draft={nav.draft}
              />
            )}

            {activeTab === 'ADMIN_ANALYTICS' && authUser.role === 'ADMIN' && <AdminAnalyticsView />}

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
            onPasswordChanged={() => {
              // A password change revokes every session, including this one.
              setPasswordChangedEmail(authUser.email);
              setAuthScreen('RESTORING');
              void handleLogout();
            }}
            onBack={() => go({ profile: false })}
          />
        </div>
      )}
    </div>
  );
}

export default App;
