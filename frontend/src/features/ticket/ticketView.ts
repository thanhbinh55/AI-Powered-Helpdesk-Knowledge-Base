import { useEffect, useState } from 'react';
import { getAccessToken, getDevActorHeader } from '../../lib/apiClient';
import { identityApi } from '../../services/identityApi';
import { TicketBackendStatus, UserRole } from '../../types/api';

export const statusName: Record<TicketBackendStatus, string> = {
  OPEN: 'Mới', IN_PROGRESS: 'Đang xử lý', WAITING_CUSTOMER: 'Chờ khách phản hồi',
  RESOLVED: 'Đã giải quyết', CLOSED: 'Đã đóng',
};

export const statusLabel = (status: TicketBackendStatus, customer = false) =>
  customer && status === 'WAITING_CUSTOMER' ? 'Cần bạn trả lời' : statusName[status];

export const formatTime = (value: string) =>
  new Intl.DateTimeFormat('vi-VN', { dateStyle: 'short', timeStyle: 'short' }).format(new Date(value));

export function errorText(error: unknown) {
  return error instanceof Error ? error.message : 'Không thể kết nối. Vui lòng thử lại.';
}

export async function currentActor() {
  const devActor = import.meta.env.DEV && !getAccessToken() && getDevActorHeader();
  const actor = devActor || await identityApi.getMyProfile();
  return { role: actor.role, id: 'userId' in actor ? actor.userId : actor.id };
}

export async function currentStaff() {
  const actor = await currentActor();
  if (actor.role === 'CUSTOMER') throw new Error('Hãy mở cổng khách hàng để xem yêu cầu của bạn.');
  return actor;
}

export type StaffTicketSelection = { id: string; role: UserRole; actorId: string; openAssignment?: boolean };

export function useLoad<T>(load: () => Promise<T>) {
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
  const active = result?.load === load && result.attempt === attempt ? result : undefined;
  return {
    data: active?.data,
    error: active?.error,
    retry: () => setAttempt(n => n + 1),
    setData: (data: T) => setResult({ load, attempt, data }),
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
