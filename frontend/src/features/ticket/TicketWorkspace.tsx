import { TicketDetail } from './TicketDetail';
import type { StaffTicketSelection } from './ticketView';

interface TicketWorkspaceProps {
  selection: StaffTicketSelection;
  onSendMessage: (ticketId: string, content: string, isInternal: boolean, suggestionId?: string) => Promise<void>;
  onChange: () => void;
  onBack: () => void;
}

export function TicketWorkspace({ selection, onSendMessage, onChange, onBack }: TicketWorkspaceProps) {
  return <section className="tk tk-workspace" aria-label="Chi tiết yêu cầu">
    <TicketDetail {...selection} onChange={onChange} onBack={onBack}
      onSend={(body, visibility, suggestionId) => onSendMessage(selection.id, body, visibility === 'INTERNAL', suggestionId)} />
  </section>;
}
