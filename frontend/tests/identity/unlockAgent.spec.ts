import { expect, test } from '@playwright/test';
import { formatClock } from '../../src/lib/formatTime';
import { capture, fail, payload, ticketRoutes } from '../ticket/fixture';

for (const width of [390, 1366]) {
  test(`admin unlocks only a currently locked agent at ${width}px`, async ({ page }) => {
    await page.setViewportSize({ width, height: 844 });
    await ticketRoutes(page, 'ADMIN');
    const agent = (id: string, fullName: string, lockedUntil?: string, enabled = true) => ({
      id, fullName, lockedUntil, enabled, email: `${id}@example.test`, role: 'AGENT', createdAt: '2026-12-06T08:00:00Z', openTicketCount: 0 });
    const until = new Date(Date.now() + 10 * 60_000).toISOString();
    const data = [agent('locked', 'Trần Bị Khóa', until), agent('expired', 'Lê Hết Hạn', '2026-12-06T08:00:00Z'),
      agent('disabled', 'Phạm Đã Nghỉ', until, false), agent('normal', 'Nguyễn Bình Thường')];
    await page.route('**/api/v1/admin/agents?**', route => route.fulfill({
      json: { data, page: { number: 0, size: 50, totalElements: data.length, totalPages: 1 } } }));
    const unlocked: string[] = [];
    await page.route('**/api/v1/admin/users/*/unlock', route => {
      unlocked.push(new URL(route.request().url()).pathname);
      return unlocked.length === 1 ? fail(route, 500, 'INTERNAL_SERVER_ERROR', 'Lỗi kiểm thử') : payload(route, data[0]);
    });
    await page.goto('/');
    const button = page.getByRole('button', { name: /^Mở khóa/ });
    await expect(button).toHaveCount(1);
    await expect(page.getByText('Tạm khóa', { exact: true })).toHaveCount(1);
    await expect(page.getByText(`Tự mở lúc ${formatClock(until)}.`)).toBeVisible();
    await capture(page, 'admin-locked-agent', width);

    await button.click();
    await expect(page.getByRole('alert')).toHaveText('Lỗi kiểm thử');
    await button.click();
    await expect(page.getByRole('status').filter({ hasText: 'Đã mở khóa tài khoản Trần Bị Khóa.' })).toBeVisible();
    await expect(button).toHaveCount(0);
    await expect(page.getByRole('alert')).toHaveCount(0);
    expect(unlocked).toEqual(Array(2).fill('/api/v1/admin/users/locked/unlock'));
  });
}
