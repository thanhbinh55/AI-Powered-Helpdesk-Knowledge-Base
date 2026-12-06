import { useCallback, useState } from 'react';
import { UserRole, KnowledgeDocument, User } from './types';
import { currentUserMock, mockKnowledgeDocuments, mockUsers } from './mock/data';
import { aiWorkflowApi } from './services/aiWorkflowApi';
import { ticketApi } from './services/ticketApi';
import { StaffTicketSelection, useLoad } from './features/ticket/ticketView';
import { Navbar, Sidebar, NavTab } from './components/layout';
import { TicketQueue, TicketWorkspace } from './features/ticket';
import { KnowledgeBaseView } from './features/knowledge';
import { CustomerPortal } from './features/customer';
import { AdminUserView } from './features/admin';
import { AIInsightsView } from './features/analytics';

export function App() {
  const [role, setRole] = useState<UserRole>('AGENT');
  const [activeTab, setActiveTab] = useState<NavTab>('QUEUE');
  const [isSidebarOpen, setIsSidebarOpen] = useState(true);
  const [isQueueCollapsed, setIsQueueCollapsed] = useState(false);
  const [selection, setSelection] = useState<(StaffTicketSelection & { opened: number }) | null>(null);
  const [ticketRevision, setTicketRevision] = useState(0);
  const [documents, setDocuments] = useState<KnowledgeDocument[]>(mockKnowledgeDocuments);
  const [users, setUsers] = useState<User[]>(mockUsers);

  const handleSelectTab = (newTab: NavTab) => {
    // Nếu đang ở tab hiện tại mà hàng đợi bị thu gọn, click lại vào tab sẽ mở lại hàng đợi (chuẩn Slack/Notion)
    if (newTab === activeTab && isQueueCollapsed) {
      setIsQueueCollapsed(false);
      return;
    }
    setActiveTab(newTab);
    setIsQueueCollapsed(false);
    if (newTab !== activeTab) setSelection(null);
  };

  const handleSendMessage = async (ticketId: string, content: string, isInternal = false, suggestionId?: string) => {
    if (!isInternal && suggestionId) {
      await aiWorkflowApi.applySuggestionAndSendReply(ticketId, suggestionId, content);
    } else {
      await ticketApi.postMessage(ticketId, { body: content, visibility: isInternal ? 'INTERNAL' : 'PUBLIC' });
    }
  };

  const counts = useLoad(useCallback(async () => {
    if (role === 'CUSTOMER') return;
    const [open, assigned] = await Promise.all([
      ticketApi.listTickets({ status: 'OPEN', size: 1 }),
      ticketApi.listTickets({ assignedTo: 'me', size: 1 }),
    ]);
    return { open: open.page.totalElements, assigned: assigned.page.totalElements };
  }, [role, activeTab, ticketRevision]));

  // Handlers for Knowledge Base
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

    setDocuments(prev => [newDoc, ...prev]);

    // Simulate completion
    setTimeout(() => {
      setDocuments(prev =>
        prev.map(d => (d.id === newDoc.id ? { ...d, status: 'READY', isPublished: true } : d))
      );
    }, 2500);
  };

  const handleTogglePublish = (id: string) => {
    setDocuments(prev =>
      prev.map(d =>
        d.id === id ? { ...d, isPublished: !d.isPublished } : d
      )
    );
  };

  const handleArchiveDocument = (id: string) => {
    setDocuments(prev =>
      prev.map(d =>
        d.id === id ? { ...d, status: 'ARCHIVED', isPublished: false } : d
      )
    );
  };

  // Handlers for Users
  const handleToggleUserActive = (userId: string) => {
    setUsers(prev =>
      prev.map(u => (u.id === userId ? { ...u, active: !u.active } : u))
    );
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
    setUsers(prev => [...prev, newUser]);
  };

  return (
    <div className="min-h-screen flex flex-col bg-slate-100 font-sans">
      {/* Top Navbar with Instant Role Switcher */}
      <Navbar
        currentRole={role}
        onRoleChange={(newRole) => {
          setRole(newRole);
          setSelection(null);
          if (newRole === 'CUSTOMER') {
            handleSelectTab('MY_TICKETS');
          } else {
            handleSelectTab('QUEUE');
          }
        }}
        currentUser={currentUserMock}
        isSidebarOpen={isSidebarOpen}
        onToggleSidebar={() => setIsSidebarOpen(!isSidebarOpen)}
      />

      {/* Main Content Area */}
      <div className="flex-1 flex overflow-hidden">
        {role === 'CUSTOMER' ? (
          // Phân hệ Customer Portal (Màn 3, 4, 5)
          <CustomerPortal onSendMessage={handleSendMessage} />
        ) : (
          // Phân hệ Agent & Admin (HelpDesk Workspace)
          <>
            {/* Column 1: Sidebar Navigation (Collapsible) */}
            <Sidebar
              currentTab={activeTab}
              onSelectTab={handleSelectTab}
              role={role}
              openTicketCount={counts.data?.open ?? 0}
              assignedTicketCount={counts.data?.assigned ?? 0}
              isOpen={isSidebarOpen}
            />

            {/* View Switching based on active tab */}
            {(activeTab === 'QUEUE' || activeTab === 'MY_TICKETS') && (
              <>
                <TicketQueue
                  key={role + activeTab}
                  mine={activeTab === 'MY_TICKETS'}
                  selectedId={selection?.id}
                  revision={ticketRevision}
                  onSelect={ticket => setSelection(previous => ({ ...ticket, opened: (previous?.opened ?? 0) + 1 }))}
                  isCollapsed={isQueueCollapsed}
                  onToggleCollapse={() => setIsQueueCollapsed(value => !value)}
                />
                {selection && <TicketWorkspace
                  key={selection.opened}
                  selection={selection}
                  onSendMessage={handleSendMessage}
                  onChange={() => setTicketRevision(value => value + 1)}
                  onBack={() => { setSelection(null); setIsQueueCollapsed(false); }}
                />}
              </>
            )}

            {activeTab === 'KNOWLEDGE_BASE' && (
              // Module B: Knowledge Base Explorer (Màn 9, 10)
              <KnowledgeBaseView
                documents={documents}
                onUploadDocument={handleUploadDocument}
                onTogglePublish={handleTogglePublish}
                onArchiveDocument={handleArchiveDocument}
              />
            )}

            {activeTab === 'AI_INSIGHTS' && (
              // Module A: AI Assistance & Analytics (FR-AI-03 & SLA)
              <AIInsightsView />
            )}

            {activeTab === 'ADMIN_USERS' && (
              // Module D: Admin User & Agent Management (Màn 11)
              <AdminUserView
                users={users}
                onToggleUserActive={handleToggleUserActive}
                onCreateAgent={handleCreateAgent}
              />
            )}

            {activeTab === 'SETTINGS' && (
              <div className="flex-1 bg-white p-8 text-left space-y-4">
                <h1 className="text-lg font-bold text-slate-900">Cấu hình hệ thống Helpdesk & KB</h1>
                <p className="text-xs text-slate-500">
                  Cấu hình các tham số Spring AI, Flyway DB connection, pgvector similarity threshold (0.75), JWT expiration (86400s).
                </p>
                <div className="p-4 bg-slate-50 border border-slate-200 rounded-xl space-y-2 text-xs font-mono">
                  <p>SPRING_AI_GEMINI_MODEL=gemini-1.5-pro</p>
                  <p>PGVECTOR_INDEX_DIMENSIONS=1536</p>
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
