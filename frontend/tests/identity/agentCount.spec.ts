import { expect, test } from '@playwright/test';
import { fail, ticketRoutes } from '../ticket/fixture';

test('a failed agent count does not hide the filtered list', async ({ page }) => {
  await ticketRoutes(page, 'ADMIN');
  const data = [{ id: 'a', fullName: 'Nguyễn Đang Làm', locked: false, lockedUntil: null, enabled: true,
    email: 'a@example.test', role: 'AGENT', createdAt: '2026-12-06T08:00:00Z', openTicketCount: 0 }];
  await page.route('**/api/v1/admin/agents?**', route => {
    const query = new URL(route.request().url()).searchParams;
    if (query.get('size') === '1') return fail(route, 503, 'SERVICE_UNAVAILABLE', 'Lỗi đếm');
    return route.fulfill({ json: { data, page: { number: 0, size: 50, totalElements: 1, totalPages: 1 } } });
  });
  await page.goto('/');
  await page.getByRole('button', { name: /^Đang hoạt động/ }).click();
  await expect(page.getByText('Nguyễn Đang Làm')).toBeVisible();
  await expect(page.getByText('Lỗi đếm')).toHaveCount(0);
});
