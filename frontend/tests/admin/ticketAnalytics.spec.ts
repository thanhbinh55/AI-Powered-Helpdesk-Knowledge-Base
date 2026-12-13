import { expect, test, type Page, type Route } from '@playwright/test';
import type { TicketAnalyticsSummaryDto } from '../../src/types/api';
import { fail, payload, ticketRoutes } from '../ticket/fixture';

const path = '/api/v1/admin/analytics/tickets/summary';
const summary: TicketAnalyticsSummaryDto = {
  generatedAt: '2026-11-16T04:10:00Z',
  totalTickets: 69,
  byStatus: [
    { status: 'CLOSED', count: 21 },
    { status: 'IN_PROGRESS', count: 19 },
    { status: 'WAITING_CUSTOMER', count: 9 },
    { status: 'RESOLVED', count: 14 },
    { status: 'OPEN', count: 6 },
  ],
  byAssignee: [
    { agentId: '1', agentName: 'Trần Quốc Bảo', enabled: true, count: 20 },
    { agentId: '2', agentName: 'Phạm Minh Đức', enabled: true, count: 18 },
    { agentId: '3', agentName: 'Hoàng Thu Trang', enabled: true, count: 15 },
    { agentId: '4', agentName: 'Lý Gia Huy', enabled: false, count: 10 },
  ],
  unassignedCount: 6,
};
const empty = { ...summary, totalTickets: 0, byStatus: [], byAssignee: [], unassignedCount: 0 };

test.use({ hasTouch: true, timezoneId: 'Asia/Ho_Chi_Minh' });

async function openAnalytics(page: Page, respond: (route: Route) => Promise<void> = route => payload(route, summary)) {
  const state = await ticketRoutes(page, 'ADMIN');
  state.handle = async (route, url) => {
    if (url.pathname !== path || route.request().method() !== 'GET') return false;
    await respond(route);
    return true;
  };
  await page.goto('/');
  await page.locator('.shell').waitFor();
  const menu = page.getByRole('button', { name: 'Mở menu' });
  if (await menu.isVisible()) await menu.click();
  const tab = page.getByRole('button', { name: 'Thống kê' });
  expect((await tab.boundingBox())!.height).toBeGreaterThanOrEqual(44);
  await tab.click();
}

test('Admin xem hai bảng cùng thang đo và tải lại số liệu', async ({ page }) => {
  let result = summary;
  await openAnalytics(page, route => payload(route, result));
  await expect(page.getByRole('button', { name: 'Thống kê' })).toHaveAttribute('aria-current', 'page');
  await expect(page.getByRole('heading', { level: 2 })).toHaveText('BẢNG THỐNG KÊ PHIẾU');
  await expect(page.locator('.analytics-copy')).toBeVisible();
  await expect(page.locator('.analytics-copy')).toHaveText('');
  await expect(page.getByText(/LIÊN\s*\d|LƯU NỘI BỘ/i)).toHaveCount(0);
  await expect(page.locator('time')).toHaveText('SỐ LIỆU LẤY LÚC 11:10 · 16/11/2026');
  const statuses = page.getByRole('region', { name: 'Theo trạng thái' });
  const agents = page.getByRole('region', { name: 'Theo người phụ trách' });
  await expect(statuses.locator('li')).toHaveText(['MỚI6', 'ĐANG XỬ LÝ19', 'CHỜ KHÁCH9', 'ĐÃ GIẢI QUYẾT14', 'ĐÃ ĐÓNG21']);
  await expect(agents.locator('li')).toHaveText(['Trần Quốc Bảo20', 'Phạm Minh Đức18', 'Hoàng Thu Trang15',
    'Lý Gia HuyĐã vô hiệu hóa10', 'Chưa phân công6']);
  await expect(agents.locator('.analytics-track span').first()).toHaveAttribute('style', /width: 95%/);
  await expect(page.getByText('Tổng: 69 phiếu')).toHaveCount(2);
  result = { ...empty, generatedAt: '2026-11-16T04:15:00Z' };
  await page.getByRole('button', { name: 'Tải lại' }).click();
  await expect(page.locator('time')).toContainText('11:15');
  await expect(page.getByText('Tổng: 0 phiếu')).toHaveCount(2);
});

test('Đang tải và khóa tải lại', async ({ page }) => {
  let release!: () => void;
  const pending = new Promise<void>(resolve => { release = resolve; });
  await openAnalytics(page, async route => {
    await pending;
    await payload(route, summary);
  });
  try {
    await expect(page.locator('article')).toHaveAttribute('aria-busy', 'true');
    await expect(page.locator('[aria-live="polite"]').getByText('Đang tải…')).toBeVisible();
    await expect(page.getByRole('button', { name: 'Tải lại' })).toBeDisabled();
  } finally {
    release();
  }
  await expect(page.locator('article')).toHaveAttribute('aria-busy', 'false');
});

test('Rỗng vẫn có năm trạng thái và nhóm chưa phân công', async ({ page }) => {
  await openAnalytics(page, route => payload(route, empty));
  await expect(page.getByText('Chưa có phiếu hỗ trợ nào trong hệ thống.')).toBeVisible();
  await expect(page.locator('article li strong')).toHaveText(Array(6).fill('0'));
  await expect(page.locator('article li').last()).toHaveText('Chưa phân công0');
  await expect(page.getByText('Tổng: 0 phiếu')).toHaveCount(2);
});

for (const error of ['500', 'Tổng lệch']) {
  test(error + ' ẩn số liệu và cho thử lại', async ({ page }) => {
    let recovered = false;
    await openAnalytics(page, route => {
      if (recovered) return payload(route, summary);
      return error === '500' ? fail(route, 500, 'INTERNAL_SERVER_ERROR') : payload(route, { ...summary, unassignedCount: 0 });
    });
    await expect(page.getByRole('alert')).toContainText('Không thể tải');
    await expect(page.locator('article li')).toHaveCount(0);
    await expect(page.getByText(/Tổng:/)).toHaveCount(0);
    recovered = true;
    await page.getByRole('button', { name: 'Thử lại' }).click();
    await expect(page.getByText('Tổng: 69 phiếu')).toHaveCount(2);
  });
}

for (const status of [401, 403]) {
  test(status + ' từ chối truy cập', async ({ page }) => {
    await openAnalytics(page, route => fail(route, status, status === 403 ? 'FORBIDDEN' : 'UNAUTHORIZED'));
    await expect(page.getByRole('alert')).toHaveText('Bạn không có quyền xem thống kê phiếu.');
    await expect(page.locator('article li')).toHaveCount(0);
    await expect(page.getByText(/Tổng:/)).toHaveCount(0);
  });
}

for (const role of ['AGENT', 'CUSTOMER'] as const) {
  test(role + ' không thấy menu và không khôi phục được tab Admin', async ({ page }) => {
    const state = await ticketRoutes(page, role);
    await page.goto('/');
    await page.locator('.shell').waitFor();
    await page.evaluate(userId => history.replaceState({ app: { userId, tab: 'ADMIN_ANALYTICS' } }, ''), role.toLowerCase());
    await page.reload();
    await page.locator('.shell').waitFor();
    await expect(page.getByRole('button', { name: 'Thống kê' })).toHaveCount(0);
    await expect(page.getByRole('heading', { name: 'Thống kê phiếu' })).toHaveCount(0);
    expect(state.calls.some(call => call.url.pathname === path)).toBe(false);
  });
}

for (const [width, height] of [[1440, 900], [1024, 768], [390, 844]]) {
  test('Không tràn ngang ở ' + width, async ({ page }) => {
    await page.setViewportSize({ width, height });
    await openAnalytics(page);
    await expect(page.getByText('Tổng: 69 phiếu')).toHaveCount(2);
    for (const selector of ['html', '.analytics', 'article']) {
      expect(await page.locator(selector).evaluate(el => el.scrollWidth <= el.clientWidth)).toBe(true);
    }
    expect((await page.getByRole('button', { name: 'Tải lại' }).boundingBox())!.height).toBeGreaterThanOrEqual(44);
    await page.evaluate(() => document.documentElement.classList.add('dark'));
    await expect(page.locator('.analytics-track span').nth(5)).toHaveCSS('background-color', 'rgb(116, 204, 230)');
  });
}
