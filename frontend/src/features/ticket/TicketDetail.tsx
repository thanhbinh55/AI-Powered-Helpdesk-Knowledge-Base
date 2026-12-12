import { useCallback, useEffect, useLayoutEffect, useRef, useState } from 'react';
import { ArrowLeft, CircleCheck, Circle, Clock, Download } from 'lucide-react';
import { vietnameseValidation } from '../../lib/vietnameseValidation';
import { useKnowledgeAction } from '../knowledge/knowledgeView';
import { ApiClientError } from '../../lib/apiClient';
import { ticketApi } from '../../services/ticketApi';
import { ArticleDraft, MessageVisibility, TicketAction, TicketBackendStatus, TicketDto, TicketEventType, UserRole } from '../../types/api';
import { AssignDialog, PriorityDialog, TicketDialog } from './TicketDialog';
import { ClassificationBadges, StatusStamp } from './TicketList';
import { Composer, Thread } from './TicketConversation';
import { formatTime } from '../../lib/formatTime';
import { errorText, priorityChange, recommendedAgent, statusName, useLoad } from './ticketView';
import { useTicketSummary } from './useCopilot';
import { buildArticleDraft } from './articleDraft';
import { setReplyDraftAccess, useReplyDraft } from './replyDrafts';

const accessDenied = (error: unknown) => error instanceof ApiClientError && (error.status === 403 || error.status === 404);

const eventNames: Record<TicketEventType, string> = {
  TICKET_CREATED: 'Tạo yêu cầu', CLAIMED: 'Nhận xử lý', ASSIGNED: 'Phân công',
  REASSIGNED: 'Chuyển người phụ trách', STATUS_CHANGED: 'Đổi trạng thái', PRIORITY_CHANGED: 'Đổi mức ưu tiên',
};

function EventHistory({ id }: { id: string }) {
  const { data, error, retry } = useLoad(useCallback(() => ticketApi.listEvents(id), [id]));
  if (error) return <p role="alert">{error} <button onClick={retry}>Thử lại</button></p>;
  if (!data) return <p role="status">Đang tải lịch sử…</p>;
  if (!data.length) return <p className="tk-history">Chưa có thay đổi nào.</p>;
  return <ol className="tk-history">{data.map(e => {
    const after = typeof e.newValue === 'object' && e.newValue ? e.newValue : {};
    return <li key={e.id}><strong>{eventNames[e.eventType]}</strong>
      {e.eventType === 'PRIORITY_CHANGED' && <span> · {priorityChange(e)}</span>}
      {typeof after.status === 'string' && after.status in statusName && ' · ' + statusName[after.status as keyof typeof statusName]}
      {(typeof after.assignedAgentName === 'string' || typeof after.assignedAgentId === 'string') && (
        <small>Người phụ trách · {typeof after.assignedAgentName === 'string' ? after.assignedAgentName : String(after.assignedAgentId)}</small>
      )}
      <small>{formatTime(e.createdAt)} · {e.actorName || e.actorId || 'Hệ thống'}</small></li>;
  })}</ol>;
}

const nextStep: Record<TicketBackendStatus, string> = {
  OPEN: 'Yêu cầu đã được ghi nhận và đang chờ nhân viên nhận xử lý. Bạn có thể bổ sung thông tin ngay trong hội thoại.',
  IN_PROGRESS: 'Nhân viên đang xử lý yêu cầu và sẽ trả lời trong hội thoại này.',
  WAITING_CUSTOMER: 'Nhân viên cần thêm thông tin. Hãy trả lời trong hội thoại để phiếu được xử lý tiếp.',
  RESOLVED: 'Nhân viên đã đánh dấu giải quyết xong. Hãy xác nhận đóng, hoặc mở lại nếu vấn đề vẫn còn.',
  CLOSED: 'Phiếu đã kết thúc. Nếu cần hỗ trợ thêm, hãy tạo yêu cầu mới.',
};

function AttachmentDownload({ id, name }: { id: string; name: string }) {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  async function download() {
    setBusy(true);
    setError('');
    try {
      const blob = await ticketApi.downloadAttachment(id);
      const link = document.createElement('a');
      link.href = URL.createObjectURL(blob);
      link.download = name;
      link.click();
      window.setTimeout(() => URL.revokeObjectURL(link.href), 1000);
    } catch (err) {
      setError(errorText(err));
    } finally {
      setBusy(false);
    }
  }
  return <div className="tk-attachment">
    <button type="button" disabled={busy} onClick={download}>
      <Download size={16} aria-hidden="true" />{busy ? 'Đang tải…' : 'Tải tệp'}
    </button>
    <span>{name}</span>
    {error && <p role="alert">{error}</p>}
  </div>;
}

function CustomerAside({ ticket }: { ticket: TicketDto }) {
  return <aside className="tk-aside">
    <section className="tk-next"><h2>Bước tiếp theo</h2><p>{nextStep[ticket.status]}</p></section>
    <section className="tk-info"><h2>Thông tin yêu cầu</h2><dl>
      <div><dt className="tk-kicker">Mã yêu cầu</dt><dd>{ticket.ticketNumber}</dd></div>
      <div><dt className="tk-kicker">Gửi lúc</dt><dd>{formatTime(ticket.createdAt)}</dd></div>
      <div><dt className="tk-kicker">Cập nhật</dt><dd>{formatTime(ticket.updatedAt)}</dd></div>
    </dl></section>
  </aside>;
}

type Props = {
  id: string; role: UserRole; actorId: string; openAssignment?: boolean;
  copilotSlot?: HTMLDivElement | null;
  onBack: () => void; onAccessLost?: () => void; onChange: (claimed?: boolean) => void; onCreate?: () => void;
  onComposeArticle?: (draft: ArticleDraft) => void;
  onSend: (body: string, visibility: MessageVisibility, suggestionId?: string) => Promise<void>;
};
export function TicketDetail({ id, role, actorId, openAssignment, copilotSlot, onBack, onAccessLost, onChange, onCreate, onComposeArticle, onSend }: Props) {
  const [revision, setRevision] = useState(0);
  const [history, setHistory] = useState(false);
  const [dialog, setDialog] = useState<'close' | 'assign' | 'question' | 'priority' | 'conflict' | null>(openAssignment ? 'assign' : null);
  const [question, setQuestion] = useState('');
  const [claimConflict, setClaimConflict] = useState(false);
  const [error, setError] = useState<{ message: string; atRouting: boolean }>();
  const [quickAssigning, setQuickAssigning] = useState(false);
  const [busy, setBusy] = useState(false);
  const changing = useRef(false);
  const assignmentOpened = useRef(false);
  const assignmentButton = useRef<HTMLButtonElement>(null);
  const backButton = useRef<HTMLButtonElement>(null);
  useLayoutEffect(() => {
    if (role !== 'CUSTOMER' && window.matchMedia('(max-width: 767px)').matches) {
      backButton.current?.focus();
    }
  }, [role]);
  useLayoutEffect(() => {
    if (dialog === 'assign') assignmentOpened.current = true;
    if (!dialog && !busy && assignmentOpened.current) {
      assignmentOpened.current = false;
      requestAnimationFrame(() => (assignmentButton.current ?? backButton.current)?.focus());
    }
  }, [dialog, busy]);
  const summary = useTicketSummary(id);
  const compose = useKnowledgeAction();
  const composeButton = useRef<HTMLButtonElement>(null);
  const { setDraft } = useReplyDraft(actorId, id);
  const [stamped, setStamped] = useState<TicketBackendStatus>();
  const load = useCallback(async () => {
    try {
      const [ticket, messages, changes] = await Promise.all([
        ticketApi.getTicket(id), ticketApi.listMessages(id),
        role === 'CUSTOMER' ? ticketApi.listStatusChanges(id).catch(() => undefined) : undefined,
      ]);
      if (role === 'CUSTOMER') {
        return { ticket, messages, events: changes ?? [], statusChangesUnavailable: !changes };
      }
      const events = role === 'ADMIN' || (role === 'AGENT' && ticket.assignedAgentId === actorId)
        ? await ticketApi.listEvents(id).catch(() => undefined) : [];
      return { ticket, messages, events: events ?? [], statusChangesUnavailable: !events };
    } catch (error) {
      if (accessDenied(error)) return null;
      throw error;
    }
  }, [id, revision, role, actorId]);
  const { data, error: loadError, retry, setData } = useLoad(load, true);
  useEffect(() => {
    if (role === 'AGENT' && data === null && !(claimConflict && dialog === 'conflict')) onAccessLost?.();
  }, [data, role, claimConflict, dialog, onAccessLost]);
  const ticket = data?.ticket;
  const customer = role === 'CUSTOMER';
  const recommendation = ticket && recommendedAgent(ticket, role);
  const recommendedId = recommendation && ticket?.recommendedAgentId;
  const canRateFeedback = !customer && role === 'AGENT' && ticket?.assignedAgentId === actorId;
  const assigned = !!ticket && (role === 'ADMIN' || ticket.assignedAgentId === actorId);
  const writable = !!ticket && ticket.status !== 'RESOLVED' && ticket.status !== 'CLOSED';
  const requiresAssignment = !customer && ticket?.status === 'OPEN';
  useLayoutEffect(() => {
    if (data === undefined) return;
    setReplyDraftAccess(actorId, id, writable && (customer || assigned) && !requiresAssignment, writable && !customer && assigned);
  }, [data, actorId, id, writable, customer, assigned, requiresAssignment]);

  async function change(action: () => Promise<unknown>, opts: { mode?: 'claim' | 'recommended-assignment'; suggestionId?: string } = {}) {
    if (changing.current) return false;
    const claiming = opts.mode === 'claim';
    const quickAssignment = opts.mode === 'recommended-assignment';
    const suggestionId = opts.suggestionId;
    changing.current = true;
    setBusy(true);
    setQuickAssigning(quickAssignment);
    setError(undefined);
    try {
      await action();
      setDialog(null);
      onChange(claiming);
      // The old ticket stays on screen until the new one arrives.
      const fresh = await load().catch(() => undefined);
      if (fresh) {
        setData(fresh);
        if (fresh.ticket.status !== ticket?.status) setStamped(fresh.ticket.status);
      } else if (fresh === null) setData(null);
      else setRevision(n => n + 1);
      return true;
    } catch (e) {
      if (role === 'AGENT' && accessDenied(e)) {
        const fresh = await load().catch(() => undefined);
        if (fresh !== undefined) setData(fresh);
        if (fresh !== null) setError({ message: errorText(e), atRouting: quickAssignment });
      } else if (e instanceof ApiClientError && e.status === 409 && ['TICKET_VERSION_CONFLICT', 'TICKET_ALREADY_CLAIMED'].includes(e.code)) {
        if (suggestionId && e.code === 'TICKET_VERSION_CONFLICT') {
          setDraft(previous => ({ ...previous, staleSuggestionId: suggestionId }));
        } else {
          setClaimConflict(claiming);
          setDialog('conflict');
        }
        if (!claiming) setRevision(n => n + 1);
        onChange();
      } else {
        setError({ message: errorText(e), atRouting: quickAssignment });
      }
      return false;
    } finally { changing.current = false; setBusy(false); setQuickAssigning(false); }
  }
  function dismissDialog() {
    setError(undefined);
    setDialog(null);
  }
  function transition(action: TicketAction) {
    if (ticket) void change(() => ticketApi.transitionTicket(id, { action, version: ticket.version }));
  }
  return <><article className="tk-detail">
    <button className="tk-back" ref={backButton} onClick={onBack}><ArrowLeft size={16} aria-hidden="true" />Về danh sách</button>
    {loadError || (data === null && role !== 'AGENT')
      ? <p role="alert">{loadError || 'Bạn không còn quyền truy cập phiếu này.'} <button onClick={retry}>Thử lại</button></p>
      : !data || !ticket ? <p role="status">Đang tải phiếu…</p> : <>
        <header className="tk-slip">
          <div className="tk-slip-stub tk-perforation">
            <span className="tk-kicker">Phiếu tiếp nhận</span>
            <span className="tk-number">{ticket.ticketNumber}</span>
          </div>
          <div className="tk-slip-body">
            <h1>{ticket.subject}</h1>
            <div className="tk-slip-fields">
              {!customer && ticket.requesterName && <div>
                <span className="tk-kicker">Khách hàng</span><strong>{ticket.requesterName}</strong>
              </div>}
              {(customer || role === 'ADMIN') && <div>
                <span className="tk-kicker">Người phụ trách</span><strong>{ticket.assignedAgentName || 'Chưa có'}</strong>
              </div>}
              <div><span className="tk-kicker">Tiếp nhận</span>
                <time dateTime={ticket.createdAt}>{formatTime(ticket.createdAt)}</time>
              </div>
              {customer && <StatusStamp key={ticket.status} status={ticket.status} stamped={stamped === ticket.status} customer />}
            </div>
            {!customer && <StatusStamp key={ticket.status} status={ticket.status} stamped={stamped === ticket.status} />}
            {!customer && <div className="tk-priority">
              <ClassificationBadges ticket={ticket} detail />
              {assigned && writable && <button type="button" disabled={busy} aria-haspopup="dialog"
                onClick={() => { setError(undefined); setDialog('priority'); }}>Đổi mức ưu tiên</button>}
            </div>}
            {ticket.attachmentName && <AttachmentDownload key={ticket.id} id={ticket.id} name={ticket.attachmentName} />}
          </div>
        </header>
        {customer && <ol className="tk-progress" aria-label="Tiến trình yêu cầu">
          {['Đã tiếp nhận', 'Đang xử lý', 'Đã giải quyết', 'Đã đóng'].map((s, i) => {
            const reached = { OPEN: 0, IN_PROGRESS: 1, WAITING_CUSTOMER: 1, RESOLVED: 2, CLOSED: 3 }[ticket.status];
            const step = i > reached ? 'next' : i === 1 && reached === 1 ? 'current' : 'done';
            const Icon = { next: Circle, current: Clock, done: CircleCheck }[step];
            return <li key={s} data-step={step} aria-current={i === reached ? 'step' : undefined}><Icon size={18} aria-hidden="true" />{s}</li>;
          })}</ol>}
        {!customer && <div className="tk-actions">
          {role === 'AGENT' && ticket.status === 'OPEN' && <button className="tk-primary" disabled={busy}
            onClick={() => change(() => ticketApi.claimTicket(id, {
              version: ticket.version, claimReceipt: ticket.claimReceipt,
            }), { mode: 'claim' })}>Nhận xử lý</button>}
          {role === 'AGENT' && ticket.status === 'OPEN' && <small>Nhận phiếu để trả lời khách hoặc dùng trợ lý AI.</small>}
          {role === 'ADMIN' && writable && <div className="tk-slip-routing">
            {recommendation && <span className="tk-recommendation">Gợi ý: {recommendation}</span>}
            {recommendedId && <button type="button" className="tk-primary" disabled={busy} aria-label={`Gán ngay cho ${recommendation}`} onClick={() => void change(
              () => ticketApi.assignTicket(id, { assignedAgentId: recommendedId, version: ticket.version }),
              { mode: 'recommended-assignment' },
            )}>{quickAssigning ? 'Đang gán…' : 'Gán ngay'}</button>}
            <button ref={assignmentButton} className={recommendedId || ticket.status === 'IN_PROGRESS' ? undefined : 'tk-primary'} disabled={busy} onClick={() => { setError(undefined); setDialog('assign'); }}>
              {ticket.assignedAgentId ? 'Chuyển người phụ trách' : 'Phân công'}</button>
            {quickAssigning && <span className="sr-only" role="status">Đang phân công…</span>}
            {error?.atRouting && <p role="alert">{error.message}</p>}
          </div>}
          {assigned && ticket.status === 'IN_PROGRESS' && <>
            <button disabled={busy} onClick={() => { setError(undefined); setDialog('question'); }}>Yêu cầu thêm thông tin</button>
            <button className="tk-primary" disabled={busy} onClick={() => transition('RESOLVE')}>Đánh dấu đã giải quyết</button></>}
          {role === 'ADMIN' && !writable && onComposeArticle && <>
            <button type="button" ref={composeButton} className="tk-primary" disabled={compose.busy} aria-describedby="tk-compose-hint"
              onClick={() => void compose.run(async () => buildArticleDraft(ticket, data.messages, summary.data ?? await summary.generate(true)), draft => {
                if (composeButton.current && !composeButton.current.closest('[hidden]')) onComposeArticle(draft);
              })}>{compose.busy ? 'Đang tạo bản nháp…' : 'Soạn bài từ phiếu này'}</button>
            <small id="tk-compose-hint">Bài viết dành cho mọi khách hàng. Không đưa dữ liệu cá nhân vào bài.</small>
            {compose.busy && <span className="sr-only" role="status">Đang tạo bản nháp…</span>}
          </>}
        </div>}
        {assigned && !customer && <nav className="tk-tabs" aria-label="Chi tiết phiếu">
          <button aria-pressed={!history} onClick={() => setHistory(false)}>Hội thoại</button>
          <button aria-pressed={history} onClick={() => setHistory(true)}>Lịch sử yêu cầu</button></nav>}
        {history && assigned ? <EventHistory key={ticket.version} id={id} /> : <>
          <Thread messages={data.messages} events={data.events} role={role} actorId={actorId || ticket.requesterId} />
          {data.statusChangesUnavailable && <p role="status">Chưa tải được các mốc trạng thái. <button onClick={retry}>Thử lại</button></p>}
          {ticket.status === 'WAITING_CUSTOMER' && <p className="tk-notice">{customer
            ? 'Nhân viên đang chờ bạn bổ sung thông tin.' : 'Đang chờ khách hàng phản hồi.'}</p>}
          {(assigned || (customer && writable)) && <Composer key={String(writable)} id={id} ticketNumber={ticket.ticketNumber} staff={!customer} busy={busy} readOnly={!writable} requiresAssignment={requiresAssignment} summary={summary}
            actorId={actorId} canRateFeedback={canRateFeedback} copilotSlot={copilotSlot} startCopilotClosed={openAssignment}
            onSend={(body, visibility, suggestionId) => change(() => onSend(body, visibility, suggestionId), { suggestionId })} />}
          {ticket.status === 'RESOLVED' && <section className="tk-notice"><h3>Phiếu đã giải quyết · Chờ xác nhận</h3>
            <p>{customer ? 'Vấn đề đã ổn chưa? Đóng phiếu nếu xong, hoặc mở lại để nhân viên xử lý tiếp.'
              : role === 'ADMIN' ? 'Bạn có thể xác nhận đóng phiếu đã giải quyết.'
              : 'Khách hàng có thể mở lại phiếu. Khách hàng hoặc quản trị viên có thể xác nhận đóng.'}</p>
            {(customer || role === 'ADMIN') && <div className="tk-actions">
              {customer && <button disabled={busy} onClick={() => transition('REOPEN')}>Mở lại yêu cầu</button>}
              <button className="tk-primary" disabled={busy} onClick={() => { setError(undefined); setDialog('close'); }}>Xác nhận đóng</button></div>}</section>}
          {ticket.status === 'CLOSED' && <section className="tk-notice"><h3>Phiếu đã đóng</h3>
            {customer && <button onClick={onCreate}>Tạo yêu cầu mới</button>}</section>}
        </>}
      </>}
    {error && !error.atRouting && !dialog && <p role="alert">{error.message}</p>}
    {dialog === 'priority' && ticket && <PriorityDialog ticket={ticket} busy={busy} error={error?.message} onClose={dismissDialog}
      onSave={(priority, version) => change(() => ticketApi.updatePriority(id, priority, version))} />}
    {dialog === 'question' && ticket && <TicketDialog title="Yêu cầu thêm thông tin" busy={busy} onClose={dismissDialog}>
      <form {...vietnameseValidation} onSubmit={async e => {
        e.preventDefault();
        if (!question.trim()) return;
        if (await change(() => ticketApi.transitionTicket(id, {
          action: 'REQUEST_INFO', version: ticket.version, question: question.trim(),
        }))) setQuestion('');
      }}>
        <label>Câu hỏi gửi cho khách hàng
          <textarea required maxLength={5000} value={question} disabled={busy} onChange={e => setQuestion(e.target.value)} />
        </label>
        {error && <p role="alert">{error.message}</p>}
        <footer><button type="button" disabled={busy} onClick={dismissDialog}>Hủy</button>
          <button className="tk-primary" disabled={busy || !question.trim()}>{busy ? 'Đang gửi…' : 'Gửi câu hỏi'}</button></footer>
      </form>
    </TicketDialog>}
    {dialog === 'close' && <TicketDialog title="Xác nhận đóng yêu cầu?" busy={busy} onClose={dismissDialog}>
      <p>Hội thoại sẽ chuyển sang chế độ chỉ đọc.</p>
      {error && <p role="alert">{error.message}</p>}
      <footer>
        <button disabled={busy} onClick={dismissDialog}>Quay lại</button>
        <button className="tk-primary" disabled={busy} onClick={() => transition('CLOSE')}>{busy ? 'Đang đóng…' : 'Đồng ý đóng'}</button></footer>
    </TicketDialog>}
    {dialog === 'assign' && ticket && <AssignDialog ticket={ticket} busy={busy} error={error?.atRouting ? '' : error?.message ?? ''} onClose={dismissDialog}
      onAssign={assignedAgentId => change(() => ticketApi.assignTicket(id, { assignedAgentId, version: ticket.version }))} />}
    {dialog === 'conflict' && <TicketDialog title={claimConflict ? 'Yêu cầu đã có nhân viên khác tiếp nhận' : 'Phiếu vừa được cập nhật'}
      onClose={() => { setDialog(null); if (claimConflict) onBack(); }}>
      <p>{claimConflict ? 'Về hàng đợi để chọn phiếu khác.' : 'Danh sách và thông tin phiếu đang được tải lại.'}</p>
      <footer><button className="tk-primary" onClick={() => { setDialog(null); if (claimConflict || loadError) onBack(); }}>
        {claimConflict ? 'Về hàng đợi' : 'Xem dữ liệu mới'}</button></footer>
    </TicketDialog>}
  </article>{customer && ticket && <CustomerAside ticket={ticket} />}</>;
}
