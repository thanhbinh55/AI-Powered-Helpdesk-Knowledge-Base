import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { CalendarDays, Search } from 'lucide-react';
import { Pagination } from '../../components/common';
import { ApiClientError } from '../../lib/apiClient';
import { formatClock, formatDay, formatTime } from '../../lib/formatTime';
import { useCursorFeed, useInfiniteScrollSentinel } from '../../lib/useCursorFeed';
import { ticketApi } from '../../services/ticketApi';
import { PageResponse, TicketBackendStatus, TicketDto, TicketSort, UserRole } from '../../types/api';
import { activeAgents, errorText, recommendedAgent, statusLabel, statusName, useLoad } from './ticketView';

const ADMIN_TICKET_PAGE_SIZE = 6;
const CURSOR_TICKET_PAGE_SIZE = 12;

export function StatusStamp({ status, customer, stamped }: { status: TicketBackendStatus; customer?: boolean; stamped?: boolean }) {
  return <span className={`tk-stamp status-${status}${stamped ? ' tk-stamped' : ''}`}>{statusLabel(status, customer)}</span>;
}

export function ClassificationBadges({ ticket, labelled, detail }: { ticket: TicketDto; labelled?: boolean; detail?: boolean }) {
  const category = ticket.category?.trim();
  const label = ticket.priority === 'URGENT' ? 'Khẩn cấp' : ticket.priority === 'HIGH' ? 'Ưu tiên cao' : ticket.priority === 'LOW' ? 'Ưu tiên thấp'
    : ticket.priority === 'NORMAL' && (category || detail) ? 'Ưu tiên thường' : '';
  if (!category && !label) return null;
  return <span className="tk-classification">
    {labelled && <span className="tk-kicker">Phân loại</span>}
    {category && <span title={category}>{category}</span>}
    {label && <span data-priority={ticket.priority}>{label}</span>}
  </span>;
}

const statuses = Object.keys(statusName) as TicketBackendStatus[];

// Match the local dates shown in the list, including days with a daylight-saving change.
function localMidnight(day: string, nextDay = false) {
  if (!day) return undefined;
  const date = new Date(day + 'T00:00:00');
  if (nextDay) date.setDate(date.getDate() + 1);
  return date.toISOString();
}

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
  const [showDates, setShowDates] = useState(false);
  const [from, setFrom] = useState('');
  const [to, setTo] = useState('');
  const [sort, setSort] = useState<TicketSort>('UPDATED_DESC');
  const [page, setPage] = useState(0);
  const [assigning, setAssigning] = useState<string>();
  const [assignError, setAssignError] = useState('');
  const assignment = useRef(false);
  const sectionRef = useRef<HTMLElement>(null);

  const customer = role === 'CUSTOMER';
  const cursorMode = role !== 'ADMIN';
  const adminLedger = role === 'ADMIN' && !selected;
  const agentList = role === 'AGENT' && !selected;
  const openQueue = role === 'AGENT' && !mine;
  const dateError = from.length > 10 || to.length > 10
    ? 'Hãy nhập năm có tối đa 4 chữ số.'
    : from && to && from > to ? 'Ngày bắt đầu phải trước hoặc trùng ngày kết thúc.' : '';
  const byCreation = sort === 'CREATED_DESC' || sort === 'CREATED_ASC';
  const timeLabel = byCreation ? 'Ngày tạo' : 'Cập nhật';
  const effectiveStatus = openQueue ? 'OPEN' : status || undefined;
  const assignedTo = mine ? 'me' : agent || undefined;
  const createdFrom = localMidnight(from);
  const createdBefore = localMidnight(to, true);

  // Admin mode: numbered offset pagination (`size=6`) fitting 1 view on desktop.
  const loadAdminPage = useCallback(async () => {
    if (!cursorMode && visible && !dateError) {
      return ticketApi.listTickets({
        q,
        page,
        size: ADMIN_TICKET_PAGE_SIZE,
        status: effectiveStatus,
        assignedTo,
        createdFrom,
        createdBefore,
        sort,
      });
    }
  }, [cursorMode, visible, dateError, q, page, effectiveStatus, assignedTo, createdFrom, createdBefore, sort, revision]);
  const { data: loadedAdmin, error: adminError, retry: retryAdmin } = useLoad(loadAdminPage, !cursorMode && visible);
  useEffect(() => {
    if (!cursorMode && loadedAdmin && page > 0 && loadedAdmin.page.totalPages > 0 && page >= loadedAdmin.page.totalPages) {
      setPage(loadedAdmin.page.totalPages - 1);
    }
  }, [cursorMode, loadedAdmin, page]);
  const lastAdmin = useRef<PageResponse<TicketDto>>();
  if (loadedAdmin) lastAdmin.current = loadedAdmin;
  const adminData = lastAdmin.current;

  // Customer & Agent queues: keyset cursor-based pagination + infinite-scroll lazy load.
  const cursorQueryKey = useMemo(
    () => JSON.stringify({ role, mine: !!mine, q, status: effectiveStatus, assignedTo, createdFrom, createdBefore, sort }),
    [role, mine, q, effectiveStatus, assignedTo, createdFrom, createdBefore, sort],
  );
  const fetchCursorPage = useCallback(
    (cursor: string | undefined, signal: AbortSignal) =>
      ticketApi.listTicketsCursor(
        {
          q,
          status: effectiveStatus,
          assignedTo,
          createdFrom,
          createdBefore,
          sort,
          cursor,
          size: CURSOR_TICKET_PAGE_SIZE,
        },
        signal,
      ),
    [q, effectiveStatus, assignedTo, createdFrom, createdBefore, sort],
  );
  const cursorFeed = useCursorFeed({
    queryKey: cursorQueryKey,
    enabled: cursorMode && visible && !dateError,
    revision,
    live: true,
    fetchPage: fetchCursorPage,
    getId: item => item.id,
  });

  // Keep existing customer results accessible while revalidating status on detail -> list return.
  const lastCursor = useRef<{ items: TicketDto[]; totalCount: number; queryKey: string }>();
  if (cursorFeed.isCurrent) {
    lastCursor.current = {
      items: cursorFeed.items,
      totalCount: cursorFeed.totalElements,
      queryKey: cursorQueryKey,
    };
  }
  const cursorDisplay = cursorFeed.isCurrent
    ? { items: cursorFeed.items, totalCount: cursorFeed.totalElements, queryKey: cursorQueryKey }
    : lastCursor.current;

  const getScrollRoot = useCallback(
    () => (customer ? sectionRef.current?.closest('.shell:not(.shell-staff)') : sectionRef.current?.closest('.tk-queue')),
    [customer],
  );
  const sentinelRef = useInfiniteScrollSentinel({
    enabled: cursorMode
      && visible
      && !dateError
      && cursorFeed.isCurrent
      && cursorFeed.hasNext
      && !cursorFeed.loadingMore
      && !cursorFeed.loadMoreError,
    onLoadMore: cursorFeed.loadMore,
    getRoot: getScrollRoot,
  });

  const isLoaded = cursorMode ? cursorFeed.isCurrent : !!loadedAdmin;
  const hasDisplayData = cursorMode ? !!cursorDisplay : !!adminData;
  const canOpenRow = cursorMode
    ? cursorFeed.isCurrent || (customer && cursorDisplay?.queryKey === cursorQueryKey && !cursorFeed.error)
    : !!loadedAdmin;
  const refreshing = canOpenRow && !isLoaded;
  const activeError = cursorMode ? cursorFeed.error : adminError;
  const activeRetry = cursorMode ? cursorFeed.retry : retryAdmin;
  const rows = cursorMode ? (cursorDisplay?.items ?? []) : (adminData?.data ?? []);
  const totalCount = cursorMode ? (cursorDisplay?.totalCount ?? rows.length) : (adminData?.page.totalElements ?? 0);

  async function assignRecommended(ticket: TicketDto) {
    if (assignment.current || !ticket.recommendedAgentId) return;
    assignment.current = true;
    setAssigning(ticket.id);
    setAssignError('');
    try {
      await ticketApi.assignTicket(ticket.id, { assignedAgentId: ticket.recommendedAgentId, version: ticket.version });
      retryAdmin();
    } catch (error) {
      if (error instanceof ApiClientError && error.status === 409) {
        setAssignError('Phiếu vừa được cập nhật. Danh sách đang được tải lại.');
        retryAdmin();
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

  return <section ref={sectionRef} className="tk-list">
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
      <button type="button" className="tk-date-toggle" aria-expanded={showDates}
        onClick={() => setShowDates(!showDates)}>
        <CalendarDays size={16} aria-hidden="true" />
        {from || to ? 'Đang lọc ngày tạo' : 'Ngày tạo'}
      </button>
      <label className="tk-sort"><span className="sr-only">Sắp xếp</span>
        <select value={sort} onChange={e => { setSort(e.target.value as TicketSort); setPage(0); }}>
          <option value="UPDATED_DESC">Cập nhật mới nhất</option>
          <option value="UPDATED_ASC">Cập nhật cũ nhất</option>
          <option value="CREATED_DESC">Ngày tạo mới nhất</option>
          <option value="CREATED_ASC">Ngày tạo cũ nhất</option>
        </select>
      </label>
      {showDates && <div className="tk-date-range" role="group" aria-label="Lọc theo ngày tạo">
        <label>Từ ngày<input type="date" value={from} max={to || '9999-12-31'}
          onChange={e => { setFrom(e.target.value); setPage(0); }} /></label>
        <label>Đến ngày<input type="date" value={to} min={from} max="9999-12-31"
          onChange={e => { setTo(e.target.value); setPage(0); }} /></label>
        <button type="button" disabled={!from && !to}
          onClick={() => { setFrom(''); setTo(''); setPage(0); }}>Xóa ngày</button>
      </div>}
    </div>
    {assignError && <p role="alert">{assignError}</p>}
    {assigning && <p className="sr-only" role="status">Đang phân công…</p>}
    {hasDisplayData && !isLoaded && !refreshing && !activeError && !dateError && <p role="status">Đang tải danh sách…</p>}
    {dateError ? <p role="alert">{dateError}</p>
      : activeError ? <p role="alert">{activeError} <button onClick={activeRetry}>Thử lại</button></p>
      : !hasDisplayData ? <p role="status">Đang tải danh sách…</p>
      : <>
        <div className={'tk-register ' + (adminLedger ? 'tk-ledger' : '')} aria-busy={!canOpenRow}>
          <header className="tk-kicker">Danh sách yêu cầu
            {refreshing ? <span role="status">Đang tải danh sách…</span>
              : <span>{totalCount} phiếu</span>}</header>
          {adminLedger && rows.length > 0 && <div className="tk-ledger-columns tk-kicker" aria-hidden="true">
            <span>Số phiếu</span><span>Yêu cầu · Khách hàng</span><span>{timeLabel}</span><span>Người phụ trách</span><span>Trạng thái</span></div>}
          {rows.map(t => {
            const timestamp = byCreation ? t.createdAt : t.updatedAt;
            const recommendation = adminLedger && recommendedAgent(t, role);
            const quickAssign = !!(recommendation && t.recommendedAgentId);
            const manualAssign = adminLedger && t.status !== 'RESOLVED' && t.status !== 'CLOSED';
            return <div key={t.id} className={adminLedger ? 'tk-admin-row' : undefined}>
              <button className="tk-row" disabled={!canOpenRow} aria-current={selected === t.id}
              onClick={event => onSelect(t, false, event.currentTarget)}>
              <span className="tk-number">{t.ticketNumber}</span>
              <strong title={adminLedger ? t.subject : undefined}>{t.subject}</strong>
              <span className={'tk-row-fields' + (agentList ? ' tk-agent-fields' : '')}>
                {!customer && <span className="tk-row-person"><span className="tk-kicker">Khách hàng</span>{t.requesterName || '—'}
                  {!agentList && <ClassificationBadges ticket={t} />}</span>}
                <span className="tk-row-time"><span className="tk-kicker">{timeLabel}</span>
                  {!selected ? formatTime(timestamp) : formatDay(timestamp) === 'Hôm nay' ? formatClock(timestamp) : formatDay(timestamp)}</span>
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
                {quickAssign && <button type="button" className="tk-assign" disabled={!!assigning || !isLoaded}
                  aria-label={`Gán ngay cho ${recommendation}`}
                  onClick={() => void assignRecommended(t)}>{assigning === t.id ? 'Đang gán…' : 'Gán ngay'}</button>}
                {manualAssign && <button type="button" className="tk-assign" aria-label={'Phân công ' + t.ticketNumber}
                  disabled={!isLoaded || assigning === t.id} onClick={event => onSelect(t, true, event.currentTarget)}>{t.assignedAgentId ? 'Chuyển giao' : 'Phân công'}</button>}
              </div>}
            </div>;
          })}
          {isLoaded && !rows.length && <p className="tk-empty">{q || status || agent || from || to ? 'Không có phiếu phù hợp với bộ lọc.' : customer ? 'Bạn chưa gửi yêu cầu nào. Bấm “Tạo yêu cầu mới” để bắt đầu.' : 'Chưa có phiếu nào.'}</p>}
        </div>
        {cursorMode ? (
          <div ref={sentinelRef} className="tk-feed-footer">
            {cursorFeed.loadingMore && <p className="tk-feed-status" aria-live="polite">Đang tải thêm phiếu…</p>}
            {cursorFeed.loadMoreError && <p role="alert">
              {cursorFeed.loadMoreError}{' '}
              <button type="button" onClick={cursorFeed.loadMore}>Thử lại</button>
            </p>}
            {cursorFeed.hasNext && !cursorFeed.loadingMore && !cursorFeed.loadMoreError && (
              <button type="button" className="tk-load-more" disabled={!canOpenRow} onClick={cursorFeed.loadMore}>
                Tải thêm phiếu
              </button>
            )}
            {!cursorFeed.hasNext && cursorFeed.loadedPages > 1 && rows.length > 0 && (
              <p className="tk-feed-end">Đã hiển thị tất cả {rows.length} phiếu.</p>
            )}
          </div>
        ) : (
          adminData && adminData.page.totalElements > 0 && (
            <Pagination
              page={adminData.page}
              onChange={setPage}
              disabled={!isLoaded}
              unit="phiếu"
              ariaLabel="Phân trang phiếu tiếp nhận"
            />
          )
        )}
      </>}
  </section>;
}
