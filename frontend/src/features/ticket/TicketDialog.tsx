import { ReactNode, useLayoutEffect, useRef, useState } from 'react';
import { activeAgents, statusName, useLoad } from './ticketView';
import { TicketDto } from '../../types/api';

export function TicketDialog({ title, busy, onClose, children }: { title: string; busy?: boolean; onClose: () => void; children: ReactNode }) {
  const ref = useRef<HTMLDialogElement>(null);
  useLayoutEffect(() => {
    const dialog = ref.current!;
    dialog.showModal();
    return () => dialog.close();
  }, []);
  return <dialog ref={ref} aria-label={title} className="tk-dialog" onCancel={e => { e.preventDefault(); if (!busy) onClose(); }}>
    <h2>{title}</h2>{children}
  </dialog>;
}

export function AssignDialog({ ticket, busy, error, onClose, onAssign }: {
  ticket: TicketDto; busy: boolean; error: string; onClose: () => void; onAssign: (id: string) => void;
}) {
  const { data, error: loadError, retry } = useLoad(activeAgents);
  const [id, setId] = useState('');
  return <TicketDialog title="Phiếu phân công" busy={busy} onClose={onClose}>
    <p className="tk-number">{ticket.ticketNumber}</p><h3>{ticket.subject}</h3>
    <p>Khách hàng · {ticket.requesterName || ticket.requesterId}</p>
    <p>Sau khi lưu · {statusName[ticket.status === 'OPEN' ? 'IN_PROGRESS' : ticket.status]}</p>
    {loadError ? <p role="alert">{loadError} <button onClick={retry}>Thử lại</button></p>
      : !data ? <p role="status">Đang tải nhân viên…</p> : <fieldset>
        <legend>Nhân viên đang hoạt động</legend>
        {data.map(a => <label key={a.id} className="tk-option">
          <input type="radio" name="assignee" checked={id === a.id} disabled={busy || a.id === ticket.assignedAgentId}
            onChange={() => setId(a.id)} /> {a.fullName}
          <small className="break-all">{a.email}</small>
          {a.openTicketCount != null && <small>{a.openTicketCount} phiếu đang mở</small>}
        </label>)}
        {!data.length && <p>Chưa có nhân viên đang hoạt động.</p>}
      </fieldset>}
    {error && <p role="alert">{error}</p>}
    <footer><button disabled={busy} onClick={onClose}>Hủy</button>
      <button className="tk-primary" disabled={!id || busy} onClick={() => onAssign(id)}>
        {busy ? 'Đang phân công…' : 'Xác nhận phân công'}
      </button></footer>
  </TicketDialog>;
}
