import { useEffect, useRef } from 'react';
import { PanelLeftClose, PanelLeftOpen } from 'lucide-react';
import { TicketList } from './TicketList';
import { currentStaff, StaffTicketSelection, useLoad } from './ticketView';
import './tickets.css';

interface TicketQueueProps {
  mine: boolean;
  selectedId?: string;
  revision: number;
  notice?: string;
  onSelect: (selection: StaffTicketSelection, trigger?: HTMLButtonElement) => void;
  isCollapsed: boolean;
  onToggleCollapse: () => void;
}

export function TicketQueue({ mine, selectedId, revision, notice, onSelect, isCollapsed, onToggleCollapse }: TicketQueueProps) {
  const { data: actor, error, retry } = useLoad(currentStaff);
  const toggleButton = useRef<HTMLButtonElement>(null);
  const heading = useRef<HTMLHeadingElement>(null);
  useEffect(() => { if (notice) heading.current?.focus(); }, [notice]);
  function toggle() {
    onToggleCollapse();
    requestAnimationFrame(() => toggleButton.current?.focus());
  }
  const isAdmin = actor?.role === 'ADMIN';
  const [title, hint] = isAdmin
    ? ['Tất cả phiếu', 'Theo dõi mọi phiếu, phân công và chuyển giao cho nhân viên.']
    : mine ? ['Phiếu của tôi', 'Các phiếu bạn đang phụ trách.']
    : ['Phiếu chưa nhận', 'Phiếu mới chưa có người phụ trách. Mở phiếu để nhận xử lý.'];
  return <>
    {isCollapsed && <button ref={toggleButton} className="tk-rail-toggle" onClick={toggle} aria-label="Mở danh sách" title="Mở danh sách"><PanelLeftOpen size={18} /></button>}
    <div role={selectedId ? undefined : 'main'} className={'tk tk-queue ' + (isAdmin ? 'tk-queue-admin ' : '') + (selectedId && !isCollapsed ? 'with-detail' : '')} hidden={isCollapsed}>
      <header className="tk-heading">
        <div><h1 ref={heading} tabIndex={-1}>{title}</h1>{!selectedId && <p>{hint}</p>}</div>
        {selectedId && !isCollapsed && <button ref={toggleButton} onClick={toggle} className="tk-quiet" aria-label="Thu gọn danh sách" title="Thu gọn danh sách"><PanelLeftClose size={18} /></button>}
      </header>
      {notice && <p role="alert" className="tk-notice">{notice}</p>}
      {error ? <p role="alert">{error} <button onClick={retry}>Thử lại</button></p>
        : actor ? <TicketList role={actor.role} mine={mine && actor.role === 'AGENT'} selected={selectedId} revision={revision}
          onSelect={(ticket, openAssignment, trigger) => onSelect({ id: ticket.id, role: actor.role, actorId: actor.id, openAssignment }, trigger)} />
        : <p>Đang tải không gian xử lý…</p>}
    </div>
  </>;
}
