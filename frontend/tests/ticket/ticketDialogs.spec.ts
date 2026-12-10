import { expect, test } from '@playwright/test';
import { fail, openLedger, payload, ticketFixture, ticketRoutes } from './fixture';

test('close confirmation stays open during the request and reports its error in place', async ({ page }) => {
  await ticketRoutes(page, 'CUSTOMER', [ticketFixture('1', { status: 'RESOLVED' })]);
  let respond!: () => void;
  let attempts = 0;
  await page.route('**/tickets/1/transitions', async route => {
    if (++attempts === 1) {
      await new Promise<void>(resolve => { respond = resolve; });
      return fail(route, 503, 'INTERNAL_SERVER_ERROR', 'Chưa thể đóng yêu cầu.');
    }
    return payload(route, {});
  });
  await page.goto('/');
  await page.getByRole('button', { name: /HD-0001/ }).click();
  const trigger = page.getByRole('button', { name: 'Xác nhận đóng', exact: true });
  await trigger.click();
  const confirm = page.getByRole('dialog', { name: 'Xác nhận đóng yêu cầu?' });
  await confirm.getByRole('button', { name: 'Đồng ý đóng' }).click();
  await expect.poll(() => Boolean(respond)).toBe(true);
  await page.keyboard.press('Escape');
  try {
    await expect(confirm).toBeVisible({ timeout: 1500 });
    await expect(confirm.getByRole('button', { name: 'Đang đóng…' })).toBeDisabled();
  } finally {
    respond();
  }
  await expect(confirm.getByRole('alert')).toHaveText('Chưa thể đóng yêu cầu.');
  await expect(confirm.getByRole('button', { name: 'Đồng ý đóng' })).toBeEnabled();
  await page.keyboard.press('Escape');
  await expect(trigger).toBeFocused();
});

test('assignment cannot be dismissed during submission and keeps its error in the dialog', async ({ page }) => {
  await ticketRoutes(page, 'ADMIN', [ticketFixture('1')]);
  await page.route('**/admin/agents?status=ACTIVE&**', route => route.fulfill({
    json: { data: [{
      id: 'agent', fullName: 'Nhân viên hỗ trợ', email: 'agent@example.test', enabled: true,
    }], page: { number: 0, totalPages: 1 } },
  }));
  let respond!: () => void;
  await page.route('**/tickets/1/assignment', async route => {
    await new Promise<void>(resolve => { respond = resolve; });
    return fail(route, 503, 'INTERNAL_SERVER_ERROR', 'Chưa thể phân công phiếu.');
  });
  await openLedger(page);
  await page.getByRole('button', { name: 'Phân công HD-0001' }).click();
  const dialog = page.getByRole('dialog', { name: 'Phiếu phân công' });
  await dialog.getByRole('radio', { name: /agent@example.test/ }).check();
  await dialog.getByRole('button', { name: 'Xác nhận phân công' }).click();
  await expect.poll(() => Boolean(respond)).toBe(true);
  await page.keyboard.press('Escape');
  try {
    await expect(dialog).toBeVisible({ timeout: 1500 });
    await expect(dialog.getByRole('button', { name: 'Đang phân công…' })).toBeDisabled();
  } finally {
    respond();
  }
  await expect(dialog.getByRole('alert')).toHaveText('Chưa thể phân công phiếu.');
  await expect(dialog.getByRole('button', { name: 'Xác nhận phân công' })).toBeEnabled();
});

test('an unreachable server is reported in Vietnamese', async ({ page }) => {
  await ticketRoutes(page, 'CUSTOMER', [ticketFixture('1', { status: 'RESOLVED' })]);
  await page.route('**/tickets/1/transitions', route => route.abort());
  await page.goto('/');
  await page.getByRole('button', { name: /HD-0001/ }).click();
  await page.getByRole('button', { name: 'Xác nhận đóng', exact: true }).click();
  const confirm = page.getByRole('dialog', { name: 'Xác nhận đóng yêu cầu?' });
  await confirm.getByRole('button', { name: 'Đồng ý đóng' }).click();
  await expect(confirm.getByRole('alert')).toHaveText('Không thể kết nối. Vui lòng thử lại.');
});
