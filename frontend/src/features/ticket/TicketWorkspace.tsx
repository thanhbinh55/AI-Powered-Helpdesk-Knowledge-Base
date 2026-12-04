import { AISuggestion, Message, Ticket } from '../../types';
import { TicketDetail } from './TicketDetail';
import { refreshQueue, selectStaffTicket, useStaffView } from './ticketView';

interface TicketWorkspaceProps {
  ticket: Ticket;
  messages: Message[];
  onSendMessage: (ticketId: string, content: string, isInternal: boolean, suggestionId?: string) => void | Promise<void>;
  onClaimTicket: (ticketId: string) => void;
  onResolveTicket: (ticketId: string) => void;
  aiSuggestion?: AISuggestion | null;
  isQueueCollapsed?: boolean;
  onToggleQueue?: () => void;
  queueTicketCount?: number;
}

export function TicketWorkspace({ isQueueCollapsed, onToggleQueue }: TicketWorkspaceProps) {
  const { selection, opened } = useStaffView();
  if (!selection) return null;
  return <section className="tk tk-workspace" aria-label="Chi tiết yêu cầu">
    <TicketDetail key={opened} {...selection} onChange={refreshQueue} onBack={() => {
      selectStaffTicket(null);
      if (isQueueCollapsed) onToggleQueue?.();
    }} />
  </section>;
}
