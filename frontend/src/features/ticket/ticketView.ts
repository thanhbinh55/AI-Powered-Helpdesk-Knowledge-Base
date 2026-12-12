import { useEffect, useRef, useState } from 'react';
import { getAccessToken, getDevActorHeader } from '../../lib/apiClient';
import { identityApi } from '../../services/identityApi';
import { TicketBackendPriority, TicketBackendStatus, TicketDto, TicketEventDto, UserRole } from '../../types/api';

export const priorityName: Record<TicketBackendPriority, string> = {
  LOW: 'Thấp', NORMAL: 'Bình thường', HIGH: 'Cao', URGENT: 'Khẩn cấp',
};

export function priorityChange(event: TicketEventDto) {
  const before = typeof event.oldValue === 'object' && event.oldValue?.priority;
  const after = typeof event.newValue === 'object' && event.newValue?.priority;
  if (typeof before !== 'string' || typeof after !== 'string') return '';
  const from = priorityName[before as TicketBackendPriority];
  const to = priorityName[after as TicketBackendPriority];
  return from && to ? `${from} → ${to}` : '';
}

export const statusName: Record<TicketBackendStatus, string> = {
  OPEN: 'Mới', IN_PROGRESS: 'Đang xử lý', WAITING_CUSTOMER: 'Chờ khách',
  RESOLVED: 'Đã giải quyết', CLOSED: 'Đã đóng',
};

export const statusLabel = (status: TicketBackendStatus, customer = false) =>
  customer && status === 'WAITING_CUSTOMER' ? 'Cần bạn trả lời' : statusName[status];

export const recommendedAgent = (ticket: TicketDto, role: UserRole) =>
  role === 'ADMIN' && ticket.status === 'OPEN' && !ticket.assignedAgentId ? ticket.recommendedAgentName?.trim() : undefined;

export function eventStatus({ newValue }: TicketEventDto) {
  const status = typeof newValue === 'object' && newValue ? newValue.status : undefined;
  return typeof status === 'string' && status in statusName ? status as TicketBackendStatus : undefined;
}

export function errorText(error: unknown) {
  return error instanceof Error ? error.message : 'Không thể kết nối. Vui lòng thử lại.';
}

export async function currentActor() {
  const devActor = import.meta.env.DEV && !getAccessToken() && getDevActorHeader();
  const actor = devActor || await identityApi.getMyProfile();
  return { role: actor.role, id: 'userId' in actor ? actor.userId : actor.id,
    fullName: 'fullName' in actor ? actor.fullName : undefined };
}

export async function currentStaff() {
  const actor = await currentActor();
  if (actor.role === 'CUSTOMER') throw new Error('Hãy mở cổng khách hàng để xem yêu cầu của bạn.');
  return actor;
}

export type StaffTicketSelection = { id: string; role: UserRole; actorId: string; openAssignment?: boolean };

const REFRESH_MS = 15_000;

/** With `live`, the visible tab re-reads quietly: the old data stays on screen and a failed read is ignored. */
export function useLoad<T>(load: () => Promise<T>, live = false) {
  const [attempt, setAttempt] = useState(0);
  const [result, setResult] = useState<{ load: typeof load; attempt: number; data?: T; error?: string }>();
  useEffect(() => {
    let current = true;
    load().then(data => {
      if (current) setResult({ load, attempt, data });
    }).catch(error => {
      if (current) setResult({ load, attempt, error: errorText(error) });
    });
    return () => { current = false; };
  }, [load, attempt]);
  const writes = useRef(0);
  useEffect(() => {
    if (!live) return;
    let current = true;
    const refresh = () => {
      if (document.hidden) return;
      const write = writes.current;
      load().then(data => {
        if (current && write === writes.current) {
          setResult(previous => previous?.load === load && previous.attempt === attempt ? { load, attempt, data } : previous);
        }
      }).catch(() => undefined);
    };
    const timer = setInterval(refresh, REFRESH_MS);
    document.addEventListener('visibilitychange', refresh);
    return () => { current = false; clearInterval(timer); document.removeEventListener('visibilitychange', refresh); };
  }, [load, attempt, live]);
  const active = result?.load === load && result.attempt === attempt ? result : undefined;
  return {
    data: active?.data,
    error: active?.error,
    retry: () => setAttempt(n => n + 1),
    setData: (data: T) => { writes.current++; setResult({ load, attempt, data }); },
  };
}

export async function activeAgents() {
  const first = await identityApi.listAgents('ACTIVE', 0, 100);
  const agents = [...first.data];
  for (let page = 1; page < first.page.totalPages; page++) {
    agents.push(...(await identityApi.listAgents('ACTIVE', page, 100)).data);
  }
  return agents.filter(a => a.enabled).sort((a, b) => (a.openTicketCount ?? 0) - (b.openTicketCount ?? 0));
}
