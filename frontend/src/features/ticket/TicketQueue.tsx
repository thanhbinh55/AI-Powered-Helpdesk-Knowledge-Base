import { TicketList } from './TicketList';
import { currentStaff, StaffTicketSelection, useLoad } from './ticketView';
import './tickets.css';

interface TicketQueueProps {
  mine: boolean;
  selectedId?: string;
  revision: number;
  onSelect: (selection: StaffTicketSelection) => void;
  isCollapsed: boolean;
  onToggleCollapse: () => void;
}

export function TicketQueue({ mine, selectedId, revision, onSelect, isCollapsed, onToggleCollapse }: TicketQueueProps) {
  const { data: actor, error, retry } = useLoad(currentStaff);
  if (isCollapsed) return <button className="tk-rail-toggle" onClick={onToggleCollapse}>Mở danh sách</button>;
  return <main className={'tk tk-queue ' + (selectedId ? 'with-detail' : '')}>
    <header className="tk-heading">
      <div><span className="tk-kicker">{actor?.role === 'ADMIN' ? 'Quản trị yêu cầu' : 'Không gian nhân viên'}</span>
        <h1>{actor?.role === 'ADMIN' ? 'Tất cả yêu cầu' : mine ? 'Yêu cầu tôi phụ trách' : 'Hàng đợi chưa nhận'}</h1></div>
      {selectedId && <button onClick={onToggleCollapse} aria-label="Thu gọn danh sách">‹</button>}
    </header>
    {error ? <p role="alert">{error} <button onClick={retry}>Thử lại</button></p>
      : actor ? <TicketList role={actor.role} mine={mine && actor.role === 'AGENT'} selected={selectedId} revision={revision}
        onSelect={(ticket, openAssignment) => onSelect({ id: ticket.id, role: actor.role, actorId: actor.id, openAssignment })} />
      : <p>Đang tải không gian xử lý…</p>}
  </main>;
}
