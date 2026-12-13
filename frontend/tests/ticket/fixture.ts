import { expect, Page, Route } from '@playwright/test';
import type { TicketDto, UserRole } from '../../src/types/api';

const date = '2026-12-06T08:00:00Z';
export const longAgent = 'Nguyễn Thị Minh Anh Phương Thảo';
export const longCategory = 'Bảo hành thiết bị nghe nhìn và phụ kiện kết nối';
export const longSubject = 'Tivi bị mất tiếng khi kết nối HDMI với đầu phát và loa ngoài sau khi cập nhật phần mềm';

export function ticketFixture(id: string, changes: Partial<TicketDto> = {}): TicketDto {
  return { id, ticketNumber: `HD-000${id}`, subject: `Yêu cầu ${id}`, status: 'OPEN', priority: 'NORMAL',
    version: 7, requesterId: 'customer', requesterName: 'Khách hàng mẫu', assignedAgentId: null,
    createdAt: date, updatedAt: date, ...changes };
}

export const payload = (route: Route, data: unknown, status = 200) => route.fulfill({ status, json: { data } });
export const fail = (route: Route, status: number, code: string, message = 'Lỗi kiểm thử') => route.fulfill({
  status, json: { error: { code, message } },
});

export async function ticketRoutes(page: Page, role: UserRole, tickets = [
  ticketFixture('1', { subject: longSubject, category: longCategory, priority: 'HIGH',
    recommendedAgentId: 'agent', recommendedAgentName: longAgent }),
  ticketFixture('2'),
]) {
  const user = { id: role.toLowerCase(), email: 'fixture@example.test', fullName: 'Người kiểm thử', role, enabled: true, createdAt: date };
  const state = {
    tickets: structuredClone(tickets),
    calls: [] as { method: string; url: URL; body: string | null }[],
    handle: null as ((route: Route, url: URL) => Promise<boolean>) | null,
  };
  const pageOf = (route: Route, data: unknown[], page = 0, size = 12) => route.fulfill({
    json: {
      data: data.slice(page * size, (page + 1) * size),
      page: {
        number: page,
        size,
        totalElements: data.length,
        totalPages: data.length ? Math.ceil(data.length / size) : 0,
      },
    },
  });
  const cursorOf = (route: Route, data: unknown[], cursor: string | null, size = 12) => {
    const offset = cursor ? Math.max(0, Number(cursor) || 0) : 0;
    const slice = data.slice(offset, offset + size);
    const hasNext = offset + slice.length < data.length;
    return route.fulfill({
      json: {
        data: slice,
        page: {
          size,
          hasNext,
          nextCursor: hasNext ? String(offset + slice.length) : null,
          totalElements: offset === 0 ? data.length : null,
        },
      },
    });
  };
  await page.route('**/api/v1/**', async route => {
    const request = route.request();
    const url = new URL(request.url());
    const path = url.pathname;
    const method = request.method();
    if (path === '/api/v1/auth/refresh') return payload(route, { accessToken: 'fixture-only', expiresInSeconds: 900, user });
    if (path === '/api/v1/users/me') return payload(route, user);
    if (path === '/api/v1/admin/agents') return pageOf(route, []);
    state.calls.push({ method, url, body: request.postData() });
    if (await state.handle?.(route, url)) return;
    if (path === '/api/v1/tickets' && method === 'POST') {
      const created = ticketFixture('3', JSON.parse(request.postData()!));
      state.tickets.push(created);
      return payload(route, created, 201);
    }
    if (path === '/api/v1/tickets/cursor') {
      const filtered = state.tickets.filter(ticket =>
        !url.searchParams.get('status') || ticket.status === url.searchParams.get('status'));
      const size = Number(url.searchParams.get('size')) || 12;
      return cursorOf(route, filtered, url.searchParams.get('cursor'), size);
    }
    if (path === '/api/v1/tickets') {
      const filtered = state.tickets.filter(ticket =>
        !url.searchParams.get('status') || ticket.status === url.searchParams.get('status'));
      const pageNum = Number(url.searchParams.get('page')) || 0;
      const size = Number(url.searchParams.get('size')) || 12;
      return pageOf(route, filtered, pageNum, size);
    }
    const match = path.match(/^\/api\/v1\/tickets\/([^/]+)(?:\/([^/]+))?$/);
    const ticket = state.tickets.find(item => item.id === match?.[1]);
    if (ticket && !match?.[2]) return payload(route, ticket);
    if (ticket && ['messages', 'events', 'ai-suggestions'].includes(match?.[2] ?? '')) return payload(route, []);
    if (ticket && match?.[2] === 'assignment' && method === 'PATCH') {
      const { assignedAgentId } = JSON.parse(request.postData()!);
      Object.assign(ticket, { assignedAgentId, assignedAgentName: ticket.recommendedAgentName, version: ticket.version + 1, status: 'IN_PROGRESS' });
      return payload(route, ticket);
    }
    return fail(route, 404, 'RESOURCE_NOT_FOUND');
  });
  return state;
}

export async function openLedger(page: Page) {
  await page.goto('/');
  await page.locator('.shell').waitFor();
  const menu = page.getByRole('button', { name: 'Mở menu', exact: true });
  if (await menu.isVisible()) await menu.click();
  await page.getByRole('button', { name: 'Phiếu tiếp nhận' }).click();
}

export async function capture(page: Page, name: string, width: number) {
  expect(await page.locator('html').evaluate(element => element.scrollWidth <= element.clientWidth)).toBe(true);
  if (process.env.SCRUM67_SHOTS) {
    await page.screenshot({ path: `${process.env.SCRUM67_SHOTS}/${name}-${width}.png` });
  }
}
