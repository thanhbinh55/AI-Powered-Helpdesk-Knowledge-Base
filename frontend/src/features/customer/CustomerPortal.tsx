import { useCallback, useState } from 'react';
import { Message, Ticket } from '../../types';
import { ticketApi } from '../../services/ticketApi';
import { TicketDetail } from '../ticket/TicketDetail';
import { TicketList } from '../ticket/TicketList';
import { currentActor, errorText, useLoad } from '../ticket/ticketView';
import '../ticket/tickets.css';

interface CustomerPortalProps {
  tickets: Ticket[];
  messages: Message[];
  onCreateTicket: (title: string, description: string, category: string) => void;
  onSendMessage: (ticketId: string, content: string) => void;
  onCloseTicket: (ticketId: string) => void;
}

function CreateTicket({ onCreated, onBack }: { onCreated: (id: string) => void; onBack: () => void }) {
  const [subject, setSubject] = useState('');
  const [description, setDescription] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  return <article className="tk-sheet">
    <button className="tk-back" onClick={onBack} disabled={busy}>← Về danh sách</button>
    <span className="tk-kicker">Phiếu yêu cầu bảo hành · Liên 1</span><h1>Tạo yêu cầu</h1>
    <div className="tk-create-grid"><form onSubmit={async e => {
      e.preventDefault();
      if (busy) return;
      setBusy(true);
      setError('');
      try { onCreated((await ticketApi.createTicket({ subject: subject.trim(), description: description.trim() })).id); }
      catch (err) { setError(errorText(err)); }
      finally { setBusy(false); }
    }}>
      <label>Tiêu đề<input required minLength={5} maxLength={150} value={subject} disabled={busy}
        onChange={e => setSubject(e.target.value)} placeholder="Ví dụ: TV mất tiếng khi kết nối HDMI" /></label>
      <label>Mô tả vấn đề<textarea required minLength={10} maxLength={5000} value={description} disabled={busy}
        onChange={e => setDescription(e.target.value)} aria-describedby="tk-description-tip" /></label>
      <small id="tk-description-tip">Từ 10 đến 5.000 ký tự. Vui lòng không gửi mật khẩu.</small>
      {error && <p role="alert">{error}</p>}
      <footer><button className="tk-primary" disabled={busy || subject.trim().length < 5 || description.trim().length < 10}>
        {busy ? 'Đang gửi…' : 'Gửi yêu cầu'}</button></footer>
    </form><aside><h3>Sau khi gửi</h3><p>Bạn sẽ nhận được mã phiếu để theo dõi yêu cầu và trao đổi với nhân viên.</p>
      <h3>Thông tin nên có sẵn</h3><p>Model thiết bị, dấu hiệu sự cố và các bước bạn đã thử.</p></aside></div>
  </article>;
}

function CustomerList({ revision, open, create }: { revision: number; open: (id: string) => void; create: () => void }) {
  const counts = useLoad(useCallback(() => Promise.all([
    ticketApi.listTickets({ status: 'WAITING_CUSTOMER', size: 1 }),
    ticketApi.listTickets({ status: 'IN_PROGRESS', size: 1 }),
  ]), [revision]));
  return <><header className="tk-hero">
    <div><span className="tk-kicker">Sổ bảo hành của bạn</span><h1>Yêu cầu của tôi</h1>
      {counts.data && <div className="tk-counters"><span>{counts.data[0].page.totalElements} cần bạn trả lời</span>
        <span>{counts.data[1].page.totalElements} đang xử lý</span></div>}</div>
    <button className="tk-blank" onClick={create}><small>Phiếu trống · Liên 1</small>+ Tạo yêu cầu mới</button>
  </header><TicketList role="CUSTOMER" revision={revision} onSelect={t => open(t.id)} /></>;
}

export function CustomerPortal(_props: CustomerPortalProps) {
  const actor = useLoad(currentActor);
  const [view, setView] = useState<'list' | 'create' | 'detail'>('list');
  const [id, setId] = useState('');
  const [revision, setRevision] = useState(0);
  function open(ticketId: string) { setId(ticketId); setView('detail'); }
  if (actor.error) return <main className="tk tk-customer"><p role="alert">{actor.error} <button onClick={actor.retry}>Thử lại</button></p></main>;
  if (!actor.data) return <main className="tk tk-customer">Đang tải cổng khách hàng…</main>;
  if (actor.data.role !== 'CUSTOMER') return <main className="tk tk-customer">Cổng này dành cho tài khoản khách hàng.</main>;
  return <main className="tk tk-customer"><div className="tk-container">
    {view === 'list' && <CustomerList revision={revision} open={open} create={() => setView('create')} />}
    {view === 'create' && <CreateTicket onCreated={open} onBack={() => setView('list')} />}
    {view === 'detail' && <TicketDetail key={id} id={id} role="CUSTOMER" actorId={actor.data.id} onBack={() => setView('list')}
      onChange={() => setRevision(n => n + 1)} onCreate={() => setView('create')} />}
  </div></main>;
}
