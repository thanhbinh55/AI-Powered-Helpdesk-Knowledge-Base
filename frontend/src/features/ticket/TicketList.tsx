import { useCallback, useState } from 'react';
import { Search } from 'lucide-react';
import { ticketApi } from '../../services/ticketApi';
import { TicketBackendStatus, TicketDto, UserRole } from '../../types/api';
import { formatClock, formatDay, formatTime } from '../../lib/formatTime';
import { activeAgents, statusLabel, statusName, useLoad } from './ticketView';

export function StatusStamp({ status, customer }: { status: TicketBackendStatus; customer?: boolean }) {
  return <span className={'tk-stamp status-' + status}>{statusLabel(status, customer)}</span>;
}

const statuses = Object.keys(statusName) as TicketBackendStatus[];

type Props = {
  role: UserRole;
  mine?: boolean;
  revision: number;
  selected?: string;
  onSelect: (ticket: TicketDto, assign?: boolean) => void;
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

export function TicketList({ role, mine, revision, selected, onSelect }: Props) {
  const [q, setQ] = useState('');
  const [status, setStatus] = useState<TicketBackendStatus | ''>('');
  const [agent, setAgent] = useState('');
  const [page, setPage] = useState(0);
  const customer = role === 'CUSTOMER';
  const openQueue = role === 'AGENT' && !mine;
  const load = useCallback(() => ticketApi.listTickets({
    q, page, size: 12, status: openQueue ? 'OPEN' : status || undefined,
    assignedTo: mine ? 'me' : agent || undefined,
  }), [q, page, status, openQueue, mine, agent, revision]);
  const { data, error, retry } = useLoad(load, true);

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
    {error ? <p role="alert">{error} <button onClick={retry}>Thử lại</button></p>
      : !data ? <p role="status">Đang tải danh sách…</p>
      : <>
        <div className={'tk-register ' + (role === 'ADMIN' ? 'tk-ledger' : '')}>
          <header className="tk-kicker">{role === 'ADMIN' ? 'Sổ tiếp nhận · Clarune' : 'Danh sách yêu cầu'}
            <span>{data.page.totalElements} phiếu</span></header>
          {role === 'ADMIN' && !selected && data.data.length > 0 && <div className="tk-ledger-columns tk-kicker" aria-hidden="true">
            <span>Số phiếu</span><span>Yêu cầu · Khách hàng</span><span>Cập nhật</span><span>Người phụ trách</span><span>Trạng thái</span></div>}
          {data.data.map(t => <div key={t.id} className={role === 'ADMIN' ? 'tk-admin-row' : undefined}>
            <button className="tk-row" aria-current={selected === t.id}
            onClick={() => onSelect(t)}>
            <span className="tk-number">{t.ticketNumber}</span>
            <strong>{t.subject}</strong>
            <span className="tk-row-fields">
              {!customer && <span className="tk-row-person"><span className="tk-kicker">Khách hàng</span>{t.requesterName || '—'}</span>}
              <span className="tk-row-time"><span className="tk-kicker">Cập nhật</span>
                {!selected ? formatTime(t.updatedAt) : formatDay(t.updatedAt) === 'Hôm nay' ? formatClock(t.updatedAt) : formatDay(t.updatedAt)}</span>
              {(customer || role === 'ADMIN') && <span className="tk-row-agent"><span className="tk-kicker">Người phụ trách</span>
                {t.assignedAgentName || (customer ? 'Chờ nhân viên nhận' : 'Chưa phân công')}</span>}
            </span>
            <StatusStamp status={t.status} customer={customer} />
            {customer && t.status === 'WAITING_CUSTOMER' &&
              <span className="tk-row-alert">Nhân viên cần bạn bổ sung thông tin để tiếp tục xử lý.<b>Trả lời</b></span>}
            </button>
            {role === 'ADMIN' && !selected && t.status !== 'RESOLVED' && t.status !== 'CLOSED' &&
              <button className="tk-assign" aria-label={'Phân công ' + t.ticketNumber}
                onClick={() => onSelect(t, true)}>{t.assignedAgentId ? 'Chuyển giao' : 'Phân công'}</button>}
          </div>)}
          {!data.data.length && <p className="tk-empty">{q || status || agent ? 'Không có phiếu phù hợp với bộ lọc.' : customer ? 'Bạn chưa gửi yêu cầu nào. Bấm “Tạo yêu cầu mới” để bắt đầu.' : 'Chưa có phiếu nào.'}</p>}
        </div>
        {data.page.totalPages > 1 && <nav className="tk-paging" aria-label="Phân trang yêu cầu">
          <button disabled={!page} onClick={() => setPage(page - 1)}>Trước</button>
          <span>Trang {page + 1} / {Math.max(1, data.page.totalPages)}</span>
          <button disabled={page + 1 >= data.page.totalPages} onClick={() => setPage(page + 1)}>Sau</button>
        </nav>}
      </>}
  </section>;
}
