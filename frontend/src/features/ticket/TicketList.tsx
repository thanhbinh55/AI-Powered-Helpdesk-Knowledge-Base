import { useCallback, useState } from 'react';
import { Search } from 'lucide-react';
import { ticketApi } from '../../services/ticketApi';
import { TicketBackendStatus, TicketDto, UserRole } from '../../types/api';
import { activeAgents, formatTime, statusName, useLoad } from './ticketView';

export function StatusStamp({ status }: { status: TicketBackendStatus }) {
  return <span className={'tk-stamp status-' + status}>{statusName[status]}</span>;
}

type Props = {
  role: UserRole;
  mine?: boolean;
  revision: number;
  selected?: string;
  onSelect: (ticket: TicketDto, assign?: boolean) => void;
};

function AgentFilter({ onChange }: { onChange: (id: string) => void }) {
  const agents = useLoad(activeAgents);
  return <label>Người phụ trách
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
  const openQueue = role === 'AGENT' && !mine;
  const load = useCallback(() => ticketApi.listTickets({
    q, page, size: 12, status: openQueue ? 'OPEN' : status || undefined,
    assignedTo: mine ? 'me' : agent || undefined,
  }), [q, page, status, openQueue, mine, agent, revision]);
  const { data, error, retry } = useLoad(load);

  return <section className="tk-list">
    <div className="tk-filters">
      <label className="tk-search"><Search size={16} aria-hidden="true" />
        <input aria-label="Tìm yêu cầu" placeholder="Tìm theo mã hoặc tiêu đề" type="search" value={q}
          onChange={e => { setQ(e.target.value); setPage(0); }} />
      </label>
      {!openQueue && <label>Trạng thái
        <select value={status} onChange={e => { setStatus(e.target.value as typeof status); setPage(0); }}>
          <option value="">Tất cả trạng thái</option>
          {Object.entries(statusName).map(([key, text]) => <option key={key} value={key}>{text}</option>)}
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
          {data.data.map(t => <div key={t.id} className={role === 'ADMIN' ? 'tk-admin-row' : undefined}>
            <button className="tk-row" aria-current={selected === t.id}
            onClick={() => onSelect(t)}>
            <span className="tk-number">{t.ticketNumber}</span>
            <strong>{t.subject}</strong>
            <span className="tk-row-meta"><StatusStamp status={t.status} />
              <small>{formatTime(t.updatedAt)}</small></span>
            </button>
            {role === 'ADMIN' && t.status !== 'RESOLVED' && t.status !== 'CLOSED' &&
              <button className="tk-assign" aria-label={'Phân công ' + t.ticketNumber}
                onClick={() => onSelect(t, true)}>{t.assignedAgentId ? 'Chuyển giao' : 'Phân công'}</button>}
          </div>)}
          {!data.data.length && <p>Không có yêu cầu phù hợp.</p>}
        </div>
        <nav className="tk-paging" aria-label="Phân trang yêu cầu">
          <button disabled={!page} onClick={() => setPage(page - 1)}>Trước</button>
          <span>Trang {page + 1} / {Math.max(1, data.page.totalPages)}</span>
          <button disabled={page + 1 >= data.page.totalPages} onClick={() => setPage(page + 1)}>Sau</button>
        </nav>
      </>}
  </section>;
}
