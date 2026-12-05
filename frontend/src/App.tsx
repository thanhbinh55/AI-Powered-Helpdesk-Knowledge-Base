import { useEffect, useState } from 'react';
import { UserRole, Ticket, Message, KnowledgeDocument, User } from './types';
import { UserProfileDto } from './types/api';
import { identityApi } from './services';
import {
  currentUserMock,
  mockTickets,
  mockMessagesByTicketId,
  mockKnowledgeDocuments,
  mockAISuggestionsByTicketId,
  mockUsers,
} from './mock/data';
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
  const [isDemoMode, setIsDemoMode] = useState(false);
  const [registeredNotice, setRegisteredNotice] = useState<string | null>(null);
  const [showProfile, setShowProfile] = useState(false);

  const [demoRole, setDemoRole] = useState<UserRole>('AGENT');
  const [activeTab, setActiveTab] = useState<NavTab>('QUEUE');
  const [isSidebarOpen, setIsSidebarOpen] = useState(true);
  const [isQueueCollapsed, setIsQueueCollapsed] = useState(false);

  // State management for Ticket/KB prototypes
  const [tickets, setTickets] = useState<Ticket[]>(mockTickets);
  const [selectedTicketId, setSelectedTicketId] = useState<string>(
    mockTickets.find((t) => t.status === 'OPEN')?.id || mockTickets[0]?.id || ''
  );
  const [messagesMap, setMessagesMap] = useState<Record<string, Message[]>>(mockMessagesByTicketId);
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
          setIsDemoMode(false);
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

  const role: UserRole = isDemoMode ? demoRole : authUser?.role || 'CUSTOMER';

  const activeDisplayUser: User = isDemoMode
    ? currentUserMock
    : authUser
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
    setIsDemoMode(false);
    setShowProfile(false);
    setRegisteredNotice(null);
    setAuthScreen('WORKSPACE');
    if (user.role === 'ADMIN') {
      setActiveTab('ADMIN_USERS');
    } else if (user.role === 'AGENT') {
      setActiveTab('QUEUE');
    }
  };

  const handleLogout = async () => {
    if (!isDemoMode) {
      await identityApi.logout().catch(() => undefined);
    }
    setAuthUser(null);
    setIsDemoMode(false);
    setShowProfile(false);
    setAuthScreen('LOGIN');
  };

  if (authScreen === 'LOGIN') {
    return (
      <LoginView
        onLoginSuccess={handleLoginSuccess}
        onNavigateRegister={() => {
          setRegisteredNotice(null);
          setAuthScreen('REGISTER');
        }}
        onEnterDemoMode={() => {
          setIsDemoMode(true);
          setShowProfile(false);
          setAuthScreen('WORKSPACE');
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

  const handleSelectTab = (newTab: NavTab) => {
    setShowProfile(false);
    if (newTab === activeTab && isQueueCollapsed) {
      setIsQueueCollapsed(false);
      return;
    }
    setActiveTab(newTab);
    setIsQueueCollapsed(false);
    if (newTab === 'QUEUE') {
      const firstOpen = tickets.find((t) => t.status === 'OPEN');
      if (firstOpen) setSelectedTicketId(firstOpen.id);
    } else if (newTab === 'MY_TICKETS') {
      const firstMy =
        tickets.find((t) => t.assignee?.id === currentUserMock.id) ||
        tickets.find((t) => t.status === 'IN_PROGRESS');
      if (firstMy) setSelectedTicketId(firstMy.id);
    }
  };

  const openTickets = tickets.filter((t) => t.status === 'OPEN');
  const myTickets = tickets.filter(
    (t) => t.assignee?.id === currentUserMock.id || t.status === 'IN_PROGRESS'
  );

  const currentTabTickets = activeTab === 'QUEUE' ? openTickets : myTickets;
  const selectedTicket =
    currentTabTickets.find((t) => t.id === selectedTicketId) ||
    currentTabTickets[0] ||
    tickets.find((t) => t.id === selectedTicketId) ||
    tickets[0];
  const currentMessages = messagesMap[selectedTicket?.id] || [];
  const currentAISuggestion = mockAISuggestionsByTicketId[selectedTicket?.id] || null;

  const handleSendMessage = (ticketId: string, content: string, isInternal = false) => {
    const newMsg: Message = {
      id: `msg-${Date.now()}`,
      ticketId,
      sender: {
        name: role === 'CUSTOMER' ? activeDisplayUser.name : currentUserMock.name,
        email: role === 'CUSTOMER' ? activeDisplayUser.email : currentUserMock.email,
        role,
        avatar:
          role === 'CUSTOMER'
            ? 'https://images.unsplash.com/photo-1492562080023-ab3db95bfbce?w=80'
            : currentUserMock.avatar,
      },
      content,
      isInternal,
      createdAt: new Date().toISOString(),
    };

    setMessagesMap((prev) => ({
      ...prev,
      [ticketId]: [...(prev[ticketId] || []), newMsg],
    }));
  };

  const handleClaimTicket = (ticketId: string) => {
    setTickets((prev) =>
      prev.map((t) =>
        t.id === ticketId
          ? {
              ...t,
              status: 'IN_PROGRESS',
              assignee: {
                id: currentUserMock.id,
                name: currentUserMock.name,
                avatar: currentUserMock.avatar,
              },
            }
          : t
      )
    );
    setActiveTab('MY_TICKETS');
    setSelectedTicketId(ticketId);
  };

  const handleResolveTicket = (ticketId: string) => {
    setTickets((prev) => prev.map((t) => (t.id === ticketId ? { ...t, status: 'RESOLVED' } : t)));
  };

  const handleCloseTicket = (ticketId: string) => {
    setTickets((prev) => prev.map((t) => (t.id === ticketId ? { ...t, status: 'CLOSED' } : t)));
  };

  const handleCreateTicket = (title: string, description: string, category: string) => {
    const newTicket: Ticket = {
      id: `tck-${Date.now()}`,
      ticketNumber: `TCK-${1032 + tickets.length}`,
      title,
      description,
      status: 'OPEN',
      priority: 'NORMAL',
      category,
      customer: {
        name: activeDisplayUser.name,
        email: activeDisplayUser.email,
        avatar: 'https://images.unsplash.com/photo-1492562080023-ab3db95bfbce?w=80',
        organization: 'Clarune Customer',
      },
      assignee: null,
      createdAt: new Date().toISOString(),
      updatedAt: new Date().toISOString(),
      slaDeadline: new Date(Date.now() + 8 * 3600 * 1000).toISOString(),
    };

    setTickets((prev) => [newTicket, ...prev]);
    setSelectedTicketId(newTicket.id);

    setMessagesMap((prev) => ({
      ...prev,
      [newTicket.id]: [
        {
          id: `msg-${Date.now()}`,
          ticketId: newTicket.id,
          sender: {
            name: newTicket.customer.name,
            email: newTicket.customer.email,
            role: 'CUSTOMER',
            avatar: newTicket.customer.avatar,
          },
          content: description,
          isInternal: false,
          createdAt: newTicket.createdAt,
        },
      ],
    }));
  };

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

  const openTicketCount = tickets.filter((t) => t.status === 'OPEN').length;
  const assignedTicketCount = tickets.filter((t) => t.assignee?.id === currentUserMock.id).length;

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
          if (newRole === 'CUSTOMER') {
            handleSelectTab('MY_TICKETS');
          } else if (newRole === 'ADMIN') {
            handleSelectTab('ADMIN_USERS');
          } else {
            handleSelectTab('QUEUE');
          }
        }}
        currentUser={activeDisplayUser}
        isSidebarOpen={isSidebarOpen}
        onToggleSidebar={() => setIsSidebarOpen(!isSidebarOpen)}
        onOpenProfile={() => setShowProfile((prev) => !prev)}
        onLogout={handleLogout}
        isLiveAuth={!isDemoMode && !!authUser}
      />

      <div className="flex-1 flex overflow-hidden">
        {showProfile ? (
          <ProfileView
            user={profileDto}
            onUserUpdated={(updated) => {
              if (!isDemoMode) setAuthUser(updated);
            }}
            onLogout={handleLogout}
            isDemoMode={isDemoMode}
          />
        ) : role === 'CUSTOMER' ? (
          <CustomerPortal
            tickets={tickets}
            messages={Object.values(messagesMap).flat()}
            onCreateTicket={handleCreateTicket}
            onSendMessage={(ticketId, content) => handleSendMessage(ticketId, content, false)}
            onCloseTicket={handleCloseTicket}
          />
        ) : (
          <>
            <Sidebar
              currentTab={activeTab}
              onSelectTab={handleSelectTab}
              role={role}
              openTicketCount={openTicketCount}
              assignedTicketCount={assignedTicketCount}
              isOpen={isSidebarOpen}
            />

            {activeTab === 'QUEUE' && (
              <>
                <TicketQueue
                  tickets={tickets.filter((t) => t.status === 'OPEN')}
                  selectedTicketId={selectedTicket?.id}
                  onSelectTicket={(t) => setSelectedTicketId(t.id)}
                  title="Hàng đợi Ticket OPEN"
                  isCollapsed={isQueueCollapsed}
                  onToggleCollapse={() => setIsQueueCollapsed(!isQueueCollapsed)}
                />

                {selectedTicket ? (
                  <TicketWorkspace
                    ticket={selectedTicket}
                    messages={currentMessages}
                    onSendMessage={handleSendMessage}
                    onClaimTicket={handleClaimTicket}
                    onResolveTicket={handleResolveTicket}
                    aiSuggestion={currentAISuggestion}
                    isQueueCollapsed={isQueueCollapsed}
                    onToggleQueue={() => setIsQueueCollapsed(!isQueueCollapsed)}
                    queueTicketCount={openTickets.length}
                  />
                ) : (
                  <div className="flex-1 flex flex-col items-center justify-center text-slate-400 text-xs space-y-3 bg-slate-50">
                    <p>Không có ticket nào trong hàng đợi</p>
                    {isQueueCollapsed && (
                      <button
                        onClick={() => setIsQueueCollapsed(false)}
                        className="px-3 py-1.5 bg-white border border-slate-200 text-helpdesk-600 font-semibold rounded-lg shadow-2xs hover:bg-helpdesk-50 transition"
                      >
                        Mở lại hàng đợi ({openTickets.length})
                      </button>
                    )}
                  </div>
                )}
              </>
            )}

            {activeTab === 'MY_TICKETS' && (
              <>
                <TicketQueue
                  tickets={tickets.filter((t) => t.assignee?.id === currentUserMock.id)}
                  selectedTicketId={selectedTicket?.id}
                  onSelectTicket={(t) => setSelectedTicketId(t.id)}
                  title="Ticket tôi đang xử lý"
                  isCollapsed={isQueueCollapsed}
                  onToggleCollapse={() => setIsQueueCollapsed(!isQueueCollapsed)}
                />

                {selectedTicket ? (
                  <TicketWorkspace
                    ticket={selectedTicket}
                    messages={currentMessages}
                    onSendMessage={handleSendMessage}
                    onClaimTicket={handleClaimTicket}
                    onResolveTicket={handleResolveTicket}
                    aiSuggestion={currentAISuggestion}
                    isQueueCollapsed={isQueueCollapsed}
                    onToggleQueue={() => setIsQueueCollapsed(!isQueueCollapsed)}
                    queueTicketCount={myTickets.length}
                  />
                ) : (
                  <div className="flex-1 flex flex-col items-center justify-center text-slate-400 text-xs space-y-3 bg-slate-50">
                    <p>Bạn chưa nhận ticket nào</p>
                    {isQueueCollapsed && (
                      <button
                        onClick={() => setIsQueueCollapsed(false)}
                        className="px-3 py-1.5 bg-white border border-slate-200 text-helpdesk-600 font-semibold rounded-lg shadow-2xs hover:bg-helpdesk-50 transition"
                      >
                        Mở lại hàng đợi ({myTickets.length})
                      </button>
                    )}
                  </div>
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
                isLiveAuth={!isDemoMode && !!authUser}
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
