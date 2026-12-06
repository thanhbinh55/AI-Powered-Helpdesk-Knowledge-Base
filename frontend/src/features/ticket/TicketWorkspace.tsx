import React, { useState, useRef, useEffect, useId } from 'react';
import { Sparkles } from 'lucide-react';
import { Ticket, Message } from '../../types';
import type { AISuggestionCitationDto } from '../../types/api';
import { TicketIssuePane } from './components/TicketIssuePane';
import { TicketChatPane } from './components/TicketChatPane';
import { CitationModal } from './components/CitationModal';
import { AISuggestionCard, type CopilotView } from './components/AISuggestionCard';
import { useCopilot } from './useCopilot';

interface TicketWorkspaceProps {
  ticket: Ticket;
  messages: Message[];
  /**
   * suggestionId is set when the PUBLIC reply started from "Chèn vào phản hồi":
   * send it with aiWorkflowApi.applySuggestionAndSendReply so the suggestion becomes APPLIED.
   */
  onSendMessage: (ticketId: string, content: string, isInternal: boolean, suggestionId?: string) => void | Promise<void>;
  onClaimTicket: (ticketId: string) => void;
  onResolveTicket: (ticketId: string) => void;
  isQueueCollapsed?: boolean;
  onToggleQueue?: () => void;
  queueTicketCount?: number;
}

const DESKTOP_QUERY = '(min-width: 1280px)';

export const TicketWorkspace: React.FC<TicketWorkspaceProps> = ({
  ticket,
  messages,
  onSendMessage,
  onClaimTicket,
  onResolveTicket,
  isQueueCollapsed = false,
  onToggleQueue,
  queueTicketCount,
}) => {
  const [replyText, setReplyText] = useState('');
  const [linkedSuggestionId, setLinkedSuggestionId] = useState<string>();
  const [view, setView] = useState<CopilotView>(null);
  const [discardStep, setDiscardStep] = useState<'confirm' | 'error' | null>(null);
  const [selectedCitation, setSelectedCitation] = useState<AISuggestionCitationDto | null>(null);
  const [isDesktop, setIsDesktop] = useState(() => window.matchMedia(DESKTOP_QUERY).matches);
  const textareaRef = useRef<HTMLTextAreaElement>(null);
  const triggerRef = useRef<HTMLButtonElement>(null);
  const panelId = useId();
  const copilot = useCopilot(ticket.id);
  const panelOpen = view !== null;

  useEffect(() => {
    const desktop = window.matchMedia(DESKTOP_QUERY);
    const update = (event: MediaQueryListEvent) => setIsDesktop(event.matches);
    desktop.addEventListener('change', update);
    return () => desktop.removeEventListener('change', update);
  }, []);

  // Khi chuyển ticket khác: đóng Copilot và xóa nháp
  useEffect(() => {
    setReplyText('');
    setLinkedSuggestionId(undefined);
    setView(null);
    setDiscardStep(null);
    setSelectedCitation(null);
  }, [ticket.id]);

  // An emptied composer no longer carries the AI draft.
  useEffect(() => {
    if (!replyText.trim()) setLinkedSuggestionId(undefined);
  }, [replyText]);

  const closePanel = () => {
    setDiscardStep(null);
    setView(null);
    requestAnimationFrame(() => triggerRef.current?.focus());
  };

  const togglePanel = () => {
    if (panelOpen) {
      closePanel();
      return;
    }
    setView('suggestion');
    void copilot.loadHistory();
    // Queue + chat + Copilot leave the issue pane ~160px wide at 1440px.
    if (isDesktop && !isQueueCollapsed) onToggleQueue?.();
  };

  const toggleHistory = () => {
    setDiscardStep(null);
    if (view === 'history') {
      setView('suggestion');
    } else {
      setView('history');
      void copilot.loadHistory();
    }
  };

  const insert = () => {
    const current = copilot.current;
    if (current?.status !== 'GENERATED' || current.suggestedText == null) return;
    // Also asks when re-inserting the same suggestion over the agent's edits.
    if (replyText.trim() && replyText !== current.suggestedText &&
        !window.confirm('Thay nội dung đang soạn bằng gợi ý AI?')) return;
    setReplyText(current.suggestedText);
    setLinkedSuggestionId(current.id);
    if (!isDesktop) setView(null);
    requestAnimationFrame(() => textareaRef.current?.focus());
  };

  const confirmDiscard = async () => {
    const current = copilot.current;
    if (!current) return;
    if (!(await copilot.discard(current.id))) {
      setDiscardStep('error');
      return;
    }
    setDiscardStep(null);
    if (linkedSuggestionId === current.id) setLinkedSuggestionId(undefined);
  };

  const send = async (ticketId: string, content: string, isInternal: boolean) => {
    const suggestionId = isInternal ? undefined : linkedSuggestionId;
    await onSendMessage(ticketId, content, isInternal, suggestionId);
    if (suggestionId) {
      copilot.markApplied(suggestionId);
      setLinkedSuggestionId(undefined);
    }
  };

  return (
    <div className="flex-1 flex overflow-hidden h-[calc(100vh-3.5rem)] bg-slate-100 select-none">
      {/* 1. Cột Trái: Ticket Detail & Issue Workspace */}
      <TicketIssuePane
        ticket={ticket}
        isQueueCollapsed={isQueueCollapsed}
        onToggleQueue={onToggleQueue}
        queueTicketCount={queueTicketCount}
        onClaimTicket={onClaimTicket}
        onResolveTicket={onResolveTicket}
      />

      {/* 2. Cột giữa: Chat Pane & composer */}
      <TicketChatPane
        ticket={ticket}
        messages={messages}
        onSendMessage={send}
        replyText={replyText}
        setReplyText={setReplyText}
        textareaRef={textareaRef}
        headerActions={(
          <button
            ref={triggerRef}
            type="button"
            className="inline-flex min-h-8 items-center gap-1 rounded-md border border-[#c9b5ee] bg-[#f3eefc] px-2 text-[11px] font-semibold text-[#6236b0] hover:bg-[#ebe1fa]"
            aria-expanded={panelOpen}
            aria-controls={panelId}
            onClick={togglePanel}
          >
            <Sparkles size={14} aria-hidden="true" />
            Trợ lý AI
          </button>
        )}
      />

      {/* 3. Cột Phải: AI Copilot (A03, A05, A11) */}
      <AISuggestionCard
        id={panelId}
        isDesktop={isDesktop}
        view={view}
        current={copilot.current}
        history={copilot.history}
        historyStatus={copilot.historyStatus}
        isGenerating={copilot.isGenerating}
        generateError={copilot.generateError}
        discarding={copilot.discarding}
        canGenerate={ticket.status !== 'CLOSED'}
        ticketNumber={ticket.ticketNumber}
        discardStep={discardStep}
        onClose={closePanel}
        onToggleHistory={toggleHistory}
        onReloadHistory={() => void copilot.loadHistory()}
        onSelect={id => {
          copilot.select(id);
          setView('suggestion');
        }}
        onGenerate={() => {
          setDiscardStep(null);
          void copilot.generate();
        }}
        onInsert={insert}
        onDiscard={() => setDiscardStep('confirm')}
        onConfirmDiscard={() => void confirmDiscard()}
        onCancelDiscard={() => setDiscardStep(null)}
        onViewCitation={setSelectedCitation}
      />

      <CitationModal citation={selectedCitation} onClose={() => setSelectedCitation(null)} />
    </div>
  );
};
