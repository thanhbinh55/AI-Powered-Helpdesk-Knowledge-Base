import { expect, test } from '@playwright/test';
import { fail, openLedger, payload, ticketFixture, ticketRoutes } from './fixture';

test('admin can correct automatic urgency on an open ticket and see the change in history', async ({ page }) => {
  const fixture = await ticketRoutes(page, 'ADMIN', [ticketFixture('1', { priority: 'URGENT' })]);
  const ticket = fixture.tickets[0];
  fixture.handle = async (route, url) => {
    if (url.pathname.endsWith('/priority')) {
      expect(route.request().method()).toBe('PATCH');
      expect(route.request().postDataJSON()).toEqual({ priority: 'NORMAL', version: 7 });
      ticket.priority = 'NORMAL';
      ticket.version++;
      await payload(route, ticket);
      return true;
    }
    if (url.pathname.endsWith('/events') && ticket.version === 8) {
      await payload(route, [{
        id: 'change', actorId: 'admin', actorName: 'Quản trị viên', createdAt: ticket.updatedAt,
        eventType: 'PRIORITY_CHANGED', oldValue: { priority: 'URGENT' }, newValue: { priority: 'NORMAL' },
      }]);
      return true;
    }
    return false;
  };
  await openLedger(page);
  await page.locator('.tk-row').click();
  await page.getByRole('button', { name: 'Đổi mức ưu tiên' }).click();
  const dialog = page.getByRole('dialog', { name: 'Đổi mức ưu tiên' });
  await expect(dialog.getByRole('radio')).toHaveCount(3);
  const save = dialog.getByRole('button', { name: 'Lưu ưu tiên' });
  await expect(save).toBeDisabled();
  await dialog.getByRole('radio', { name: 'Bình thường' }).check();
  await save.click();
  await expect(page.locator('.tk-slip [data-priority]')).toHaveText('Ưu tiên thường');
  await expect(page.locator('.tk-thread')).toContainText('Khẩn cấp → Bình thường');
  await page.getByRole('button', { name: 'Lịch sử yêu cầu' }).click();
  await expect(page.locator('.tk-history')).toContainText('Khẩn cấp → Bình thường');
});

test('polling during an edit cannot silently replace the expected version', async ({ page }) => {
  const fixture = await ticketRoutes(page, 'ADMIN', [ticketFixture('1', { status: 'WAITING_CUSTOMER' })]);
  fixture.handle = async (route, url) => {
    if (!url.pathname.endsWith('/priority')) return false;
    expect(route.request().postDataJSON()).toEqual({ priority: 'LOW', version: 7 });
    await fail(route, 409, 'TICKET_VERSION_CONFLICT');
    return true;
  };
  await openLedger(page);
  await page.locator('.tk-row').click();
  await page.getByRole('button', { name: 'Đổi mức ưu tiên' }).click();
  const save = page.getByRole('button', { name: 'Lưu ưu tiên' });
  await expect(save).toBeDisabled();
  await page.getByRole('radio', { name: 'Thấp' }).check();
  Object.assign(fixture.tickets[0], { priority: 'HIGH', version: 8 });
  await page.evaluate(() => document.dispatchEvent(new Event('visibilitychange')));
  await expect(page.locator('.tk-slip [data-priority]')).toHaveText('Ưu tiên cao');
  await save.click();
  await page.getByRole('button', { name: 'Xem dữ liệu mới' }).click();
  await expect(page.locator('.tk-slip [data-priority]')).toHaveText('Ưu tiên cao');
});

for (const role of ['AGENT', 'CUSTOMER', 'ADMIN'] as const) {
  test(`${role} cannot edit priority outside the permitted scope`, async ({ page }) => {
    await ticketRoutes(page, role, [ticketFixture('1', { status: role === 'ADMIN' ? 'RESOLVED' : 'OPEN' })]);
    if (role === 'ADMIN') await openLedger(page);
    else await page.goto('/');
    await page.locator('.tk-row').click();
    await expect(page.locator('.tk-slip')).toBeVisible();
    await expect(page.getByRole('button', { name: 'Đổi mức ưu tiên' })).toHaveCount(0);
  });
}
