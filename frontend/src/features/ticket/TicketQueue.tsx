import { useEffect } from 'react';
import { Ticket } from '../../types';
import { TicketList } from './TicketList';
import { currentStaff, selectStaffTicket, useLoad, useStaffView } from './ticketView';
import './tickets.css';

// Keep the shell's existing component signature while Ticket reads its own API data.
interface TicketQueueProps {
  tickets: Ticket[];
  selectedTicketId: string | null;
  onSelectTicket: (ticket: Ticket) => void;
  title?: string;
  isCollapsed?: boolean;
  onToggleCollapse?: () => void;
}

export function TicketQueue({ title, isCollapsed, onToggleCollapse }: TicketQueueProps) {
  const { data: actor, error, retry } = useLoad(currentStaff);
  const { selection, revision } = useStaffView();
  const mine = title === 'Ticket tôi đang xử lý' && actor?.role === 'AGENT';
  useEffect(() => {
    selectStaffTicket(null);
    return () => selectStaffTicket(null);
  }, [title, actor?.id]);
  if (isCollapsed) return <button className="tk-rail-toggle" onClick={onToggleCollapse}>Mở danh sách</button>;
  return <main className={'tk tk-queue ' + (selection ? 'with-detail' : '')}>
    <header className="tk-heading">
      <div><span className="tk-kicker">{actor?.role === 'ADMIN' ? 'Quản trị yêu cầu' : 'Không gian nhân viên'}</span>
        <h1>{actor?.role === 'ADMIN' ? 'Tất cả yêu cầu' : mine ? 'Yêu cầu tôi phụ trách' : 'Hàng đợi chưa nhận'}</h1></div>
      {selection && <button onClick={onToggleCollapse} aria-label="Thu gọn danh sách">‹</button>}
    </header>
    {error ? <p role="alert">{error} <button onClick={retry}>Thử lại</button></p>
      : actor ? <TicketList key={String(mine) + actor.id} role={actor.role} mine={mine} selected={selection?.id} revision={revision}
        onSelect={(ticket, openAssignment) => selectStaffTicket({ id: ticket.id, role: actor.role, actorId: actor.id, openAssignment })} />
      : <p>Đang tải không gian xử lý…</p>}
  </main>;
}
