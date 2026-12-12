import { useEffect, useRef, useState } from 'react';
import { AlertCircle } from 'lucide-react';
import { ApiClientError, getTicketSummary } from '../../services';
import { formatClock } from '../../lib/formatTime';
import type { TicketAnalyticsSummaryDto, TicketBackendStatus } from '../../types/api';
import './analytics.css';

const statuses = [
  ['OPEN', 'MỚI', 'carbon-default'],
  ['IN_PROGRESS', 'ĐANG XỬ LÝ', 'stamp-default'],
  ['WAITING_CUSTOMER', 'CHỜ KHÁCH', 'status-warning-fg'],
  ['RESOLVED', 'ĐÃ GIẢI QUYẾT', 'status-success-fg'],
  ['CLOSED', 'ĐÃ ĐÓNG', 'status-neutral-fg'],
] as const satisfies readonly [TicketBackendStatus, string, string][];

const date = new Intl.DateTimeFormat('vi-VN', { day: '2-digit', month: '2-digit', year: 'numeric' });

interface Metric {
  key: string;
  label: string;
  color: string;
  count: number;
  disabled?: boolean;
}

function prepareSummary({ byStatus, byAssignee, unassignedCount, totalTickets, generatedAt }: TicketAnalyticsSummaryDto) {
  const statusRows = statuses.map(([key, label, color]) => ({
    key, label, color, count: byStatus.find(row => row.status === key)?.count ?? 0,
  }));
  const agents: Metric[] = byAssignee.map(agent => ({
    key: agent.agentId, label: agent.agentName, color: 'teal-fg', count: agent.count, disabled: !agent.enabled,
  }));
  agents.push({ key: 'unassigned', label: 'Chưa phân công', color: 'status-neutral-fg', count: unassignedCount });

  const sum = (rows: Metric[]) => rows.reduce((total, row) => total + row.count, 0);
  if (sum(statusRows) !== totalTickets || sum(agents) !== totalTickets) throw new Error('Tổng số phiếu không khớp');
  const max = [...statusRows, ...agents].reduce((value, row) => Math.max(value, row.count), 0);
  const timestamp = formatClock(generatedAt) + ' · ' + date.format(new Date(generatedAt));
  return { statusRows, agents, max, totalTickets, generatedAt, timestamp };
}

function Metrics({ rows, title, max, total, stamps = false }: {
  rows: Metric[]; title: string; max: number; total: number; stamps?: boolean;
}) {
  return (
    <section aria-label={title}>
      <h3>{title}</h3>
      <ul>
        {rows.map(row => (
          <li key={row.key} style={{ color: 'var(--' + row.color + ')' }}>
            <span className={stamps ? 'analytics-stamp' : 'analytics-name'}>
              {row.label}
              {row.disabled && <small>Đã vô hiệu hóa</small>}
            </span>
            <span aria-hidden="true" className="analytics-track">
              <span style={{ width: (max ? Math.round(row.count / max * 100) : 0) + '%', minWidth: row.count ? 4 : 0 }} />
            </span>
            <strong>{row.count}</strong>
          </li>
        ))}
      </ul>
      <p>Tổng: {total} phiếu</p>
    </section>
  );
}

type Result = 'loading' | 'error' | 'forbidden' | ReturnType<typeof prepareSummary>;

export function AdminAnalyticsView() {
  const [result, setResult] = useState<Result>('loading');
  const [attempt, setAttempt] = useState(0);
  const sequence = useRef(0);
  const loading = result === 'loading';
  const data = typeof result === 'object' ? result : null;

  function reload() {
    setResult('loading');
    setAttempt(n => n + 1);
  }

  useEffect(() => {
    const controller = new AbortController();
    const request = ++sequence.current;
    const timer = window.setTimeout(() => {
      controller.abort();
      setResult('error');
    }, 30000);
    const current = () => request === sequence.current && !controller.signal.aborted;
    getTicketSummary(controller.signal).then(summary => {
      if (current()) setResult(prepareSummary(summary));
    }).catch(error => {
      if (current()) setResult(error instanceof ApiClientError && [401, 403].includes(error.status) ? 'forbidden' : 'error');
    }).finally(() => window.clearTimeout(timer));
    return () => {
      window.clearTimeout(timer);
      controller.abort();
    };
  }, [attempt]);

  return (
    <main className="analytics">
      <header>
        <h1 className="font-clarune-condensed">Thống kê phiếu</h1>
        <button disabled={loading} onClick={reload}>Tải lại</button>
      </header>
      <p>Số phiếu theo trạng thái và theo người phụ trách.</p>
      <div aria-live="polite">{loading && 'Đang tải…'}</div>
      <div className="analytics-stack">
        <div className="analytics-copy" aria-hidden="true">LIÊN 2 · LƯU NỘI BỘ</div>
        <article aria-busy={loading}>
          <header>
            <h2 className="font-clarune-condensed">BẢNG THỐNG KÊ PHIẾU · LIÊN 1</h2>
            {data && <time dateTime={data.generatedAt}>SỐ LIỆU LẤY LÚC {data.timestamp}</time>}
          </header>
          {loading && <div className="analytics-skeleton" aria-hidden="true" />}
          {(result === 'error' || result === 'forbidden') && (
            <div role="alert">
              <AlertCircle size={20} aria-hidden="true" />
              {result === 'forbidden' ? 'Bạn không có quyền xem thống kê phiếu.' : 'Không thể tải số liệu thống kê phiếu.'}
              {result === 'error' && <button onClick={reload}>Thử lại</button>}
            </div>
          )}
          {data && <>
            {data.totalTickets === 0 && <p role="status">Chưa có phiếu hỗ trợ nào trong hệ thống.</p>}
            <div className="analytics-columns">
              <Metrics title="Theo trạng thái" rows={data.statusRows} max={data.max} total={data.totalTickets} stamps />
              <Metrics title="Theo người phụ trách" rows={data.agents} max={data.max} total={data.totalTickets} />
            </div>
          </>}
        </article>
      </div>
    </main>
  );
}
