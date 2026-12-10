import { useCallback, useLayoutEffect, useRef, useState } from 'react';
import { Search } from 'lucide-react';
import { ApiClientError } from '../../lib/apiClient';
import { ticketApi } from '../../services/ticketApi';
import { TicketBackendStatus, TicketDto, UserRole } from '../../types/api';
import { formatClock, formatDay, formatTime } from '../../lib/formatTime';
import { activeAgents, errorText, recommendedAgent, statusLabel, statusName, useLoad } from './ticketView';

export function StatusStamp({ status, customer, stamped }: { status: TicketBackendStatus; customer?: boolean; stamped?: boolean }) {
  return <span className={`tk-stamp status-${status}${stamped ? ' tk-stamped' : ''}`}>{statusLabel(status, customer)}</span>;
}

export function ClassificationBadges({ ticket, labelled }: { ticket: TicketDto; labelled?: boolean }) {
  const category = ticket.category?.trim();
  const label = ticket.priority === 'URGENT' ? 'Khẩn cấp' : ticket.priority === 'HIGH' ? 'Ưu tiên cao' : ticket.priority === 'LOW' ? 'Ưu tiên thấp'
    : ticket.priority === 'NORMAL' && category ? 'Ưu tiên thường' : '';
  if (!category && !label) return null;
  return <span className="tk-classification">
    {labelled && <span className="tk-kicker">Phân loại</span>}
    {category && <span title={category}>{category}</span>}
    {label && <span data-priority={ticket.priority}>{label}</span>}
  </span>;
}

const statuses = Object.keys(statusName) as TicketBackendStatus[];

type Props = {
  role: UserRole;
  mine?: boolean;
  revision: number;
  selected?: string;
  visible?: boolean;
  onSelect: (ticket: TicketDto, assign?: boolean, button?: HTMLButtonElement) => void;
};

function AgentFilter({ onChange }: { onChange: (id: string) => void }) {
  const agents = useLoad(activeAgents);
  return <label><span className="sr-only">Người phụ trách</span>
    <select defaultValue="" onChange={e => onChange(e.target.value)}>
      <option value="">Tất cả nhân viên</option>
      {agents.data?.map(a => <option key={a.id} value={a.id}>{a.fullName}</option>)}
    </select>
    {agents.error && <button onClick={agents.retry} title={agents.error}>Tải lại nhân viên</button>}
  </label>;
}

export function TicketList({ role, mine, revision, selected, visible = true, onSelect }: Props) {
  const [q, setQ] = useState('');
  const [status, setStatus] = useState<TicketBackendStatus | ''>('');
  const [agent, setAgent] = useState('');
  const [page, setPage] = useState(0);
  const [assigning, setAssigning] = useState<string>();
  const [assignError, setAssignError] = useState('');
  const assignment = useRef(false);
  const previousPage = useRef<HTMLButtonElement>(null);
  const nextPage = useRef<HTMLButtonElement>(null);
  const customer = role === 'CUSTOMER';
  const adminLedger = role === 'ADMIN' && !selected;
  const agentList = role === 'AGENT' && !selected;
  const openQueue = role === 'AGENT' && !mine;
  const loadPage = useCallback(() => ticketApi.listTickets({
    q, page, size: 12, status: openQueue ? 'OPEN' : status || undefined,
    assignedTo: mine ? 'me' : agent || undefined,
  }), [q, page, status, openQueue, mine, agent]);
  const load = useCallback(async () => {
    if (visible) return loadPage();
  }, [loadPage, revision, visible]);
  const { data: loaded, error, retry } = useLoad(load, visible);
  // Keep the same customer results keyboard-accessible while their status is revalidated.
  const last = useRef<{ data: NonNullable<typeof loaded>; query: typeof loadPage }>();
  if (loaded) last.current = { data: loaded, query: loadPage };
  const data = last.current?.data;
  const canOpenRow = !!loaded || (customer && last.current?.query === loadPage);
  const refreshing = canOpenRow && !loaded;
  const showingPage = data?.page.number ?? 0;
  const totalPages = data?.page.totalPages ?? 0;
  const hasPrevious = showingPage > 0;
  const hasNext = showingPage + 1 < totalPages;
  useLayoutEffect(() => {
    if (!loaded || totalPages < 2) return;
    if (!hasNext && document.activeElement === nextPage.current) previousPage.current?.focus();
    if (!hasPrevious && document.activeElement === previousPage.current) nextPage.current?.focus();
  }, [loaded, hasNext, hasPrevious, totalPages]);

  async function assignRecommended(ticket: TicketDto) {
    if (assignment.current || !ticket.recommendedAgentId) return;
    assignment.current = true;
    setAssigning(ticket.id);
    setAssignError('');
    try {
      await ticketApi.assignTicket(ticket.id, { assignedAgentId: ticket.recommendedAgentId, version: ticket.version });
      retry();
    } catch (error) {
      if (error instanceof ApiClientError && error.status === 409) {
        setAssignError('Phiếu vừa được cập nhật. Danh sách đang được tải lại.');
        retry();
      } else {
        setAssignError(errorText(error));
      }
    } finally {
      assignment.current = false;
      setAssigning(undefined);
    }
  }

  // A ticket someone is responsible for has left the OPEN state.
  const filters = mine ? statuses.filter(s => s !== 'OPEN') : statuses;
  const filterStatus = (value: typeof status) => { setStatus(value); setPage(0); };

  return <section className="tk-list">
    {!openQueue && !selected && <nav className="tk-tabs tk-status-tabs" aria-label="Lọc theo trạng thái">
      {(['', ...filters] as const).map(s => <button key={s} aria-pressed={status === s} onClick={() => filterStatus(s)}>
        {s ? statusLabel(s, customer) : 'Tất cả'}</button>)}
    </nav>}
    <div className="tk-filters">
      <label className="tk-search"><Search size={16} aria-hidden="true" />
        <input aria-label="Tìm yêu cầu" placeholder="Tìm theo mã hoặc tiêu đề" type="search" value={q}
          onChange={e => { setQ(e.target.value); setPage(0); }} />
      </label>
      {!openQueue && selected && <label><span className="sr-only">Trạng thái</span>
        <select value={status} onChange={e => filterStatus(e.target.value as typeof status)}>
          <option value="">Tất cả trạng thái</option>
          {filters.map(s => <option key={s} value={s}>{statusName[s]}</option>)}
        </select>
      </label>}
      {role === 'ADMIN' && <AgentFilter onChange={value => { setAgent(value); setPage(0); }} />}
    </div>
    {assignError && <p role="alert">{assignError}</p>}
    {assigning && <p className="sr-only" role="status">Đang phân công…</p>}
    {data && !loaded && !refreshing && !error && <p role="status">Đang tải danh sách…</p>}
    {error ? <p role="alert">{error} <button onClick={retry}>Thử lại</button></p>
      : !data ? <p role="status">Đang tải danh sách…</p>
      : <>
        <div className={'tk-register ' + (adminLedger ? 'tk-ledger' : '')} aria-busy={!canOpenRow}>
          <header className="tk-kicker">Danh sách yêu cầu
            {refreshing ? <span role="status">Đang tải danh sách…</span>
              : <span>{data.page.totalElements} phiếu</span>}</header>
          {adminLedger && data.data.length > 0 && <div className="tk-ledger-columns tk-kicker" aria-hidden="true">
            <span>Số phiếu</span><span>Yêu cầu · Khách hàng</span><span>Cập nhật</span><span>Người phụ trách</span><span>Trạng thái</span></div>}
          {data.data.map(t => {
            const recommendation = adminLedger && recommendedAgent(t, role);
            const quickAssign = !!(recommendation && t.recommendedAgentId);
            const manualAssign = adminLedger && t.status !== 'RESOLVED' && t.status !== 'CLOSED';
            return <div key={t.id} className={adminLedger ? 'tk-admin-row' : undefined}>
              <button className="tk-row" disabled={!canOpenRow} aria-current={selected === t.id}
              onClick={event => onSelect(t, false, event.currentTarget)}>
              <span className="tk-number">{t.ticketNumber}</span>
              <strong>{t.subject}</strong>
              <span className={'tk-row-fields' + (agentList ? ' tk-agent-fields' : '')}>
                {!customer && <span className="tk-row-person"><span className="tk-kicker">Khách hàng</span>{t.requesterName || '—'}
                  {!agentList && <ClassificationBadges ticket={t} />}</span>}
                <span className="tk-row-time"><span className="tk-kicker">Cập nhật</span>
                  {!selected ? formatTime(t.updatedAt) : formatDay(t.updatedAt) === 'Hôm nay' ? formatClock(t.updatedAt) : formatDay(t.updatedAt)}</span>
                {agentList && <ClassificationBadges ticket={t} labelled />}
                {(customer || role === 'ADMIN') && <span className="tk-row-agent"><span className="tk-kicker">Người phụ trách</span>
                  {t.assignedAgentName || (customer ? 'Chờ nhân viên nhận' : 'Chưa phân công')}
                  {recommendation && <span className="tk-recommendation">Gợi ý: {recommendation}</span>}
                </span>}
              </span>
              <StatusStamp status={t.status} customer={customer} />
              {customer && t.status === 'WAITING_CUSTOMER' &&
                <span className="tk-row-alert">Nhân viên cần bạn bổ sung thông tin để tiếp tục xử lý.<b>Trả lời</b></span>}
              </button>
              {(quickAssign || manualAssign) && <div className="tk-assign-actions">
                {quickAssign && <button type="button" className="tk-assign" disabled={!!assigning || !loaded}
                  aria-label={`Gán ngay cho ${recommendation}`}
                  onClick={() => void assignRecommended(t)}>{assigning === t.id ? 'Đang gán…' : 'Gán ngay'}</button>}
                {manualAssign && <button type="button" className="tk-assign" aria-label={'Phân công ' + t.ticketNumber}
                  disabled={!loaded || assigning === t.id} onClick={event => onSelect(t, true, event.currentTarget)}>{t.assignedAgentId ? 'Chuyển giao' : 'Phân công'}</button>}
              </div>}
            </div>;
          })}
          {loaded && !data.data.length && <p className="tk-empty">{q || status || agent ? 'Không có phiếu phù hợp với bộ lọc.' : customer ? 'Bạn chưa gửi yêu cầu nào. Bấm “Tạo yêu cầu mới” để bắt đầu.' : 'Chưa có phiếu nào.'}</p>}
        </div>
        {totalPages > 1 && <nav className="tk-paging" aria-label="Phân trang yêu cầu">
          <button ref={previousPage} aria-disabled={!loaded || !hasPrevious} tabIndex={hasPrevious ? undefined : -1}
            onClick={() => { if (loaded && hasPrevious) setPage(showingPage - 1); }}>Trước</button>
          <span>Trang {showingPage + 1} / {totalPages}</span>
          <button ref={nextPage} aria-disabled={!loaded || !hasNext} tabIndex={hasNext ? undefined : -1}
            onClick={() => { if (loaded && hasNext) setPage(showingPage + 1); }}>Sau</button>
        </nav>}
      </>}
  </section>;
}
