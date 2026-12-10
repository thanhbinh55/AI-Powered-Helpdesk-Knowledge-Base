import { expect, test } from '@playwright/test';
import { fail, ticketFixture, ticketRoutes } from './fixture';

for (const trigger of ['refresh', 'send', 'messages']) {
  test(`transfer returns the old agent to the queue after a denied ${trigger}`, async ({ page }) => {
    const state = await ticketRoutes(page, 'AGENT', [
      ticketFixture('1', { status: 'IN_PROGRESS', assignedAgentId: 'agent', subject: 'Phiếu chuyển giao' }),
    ]);
    let transferred = false;
    state.handle = async (route, url) => {
      if (!transferred || !url.pathname.startsWith('/api/v1/tickets/1')) return false;
      if (trigger === 'messages' && !url.pathname.endsWith('/messages')) return false;
      await fail(route, 404, 'RESOURCE_NOT_FOUND', 'Không tìm thấy phiếu.');
      return true;
    };
    await page.goto('/');
    await page.getByRole('button', { name: 'Phiếu của tôi' }).click();
    await page.getByRole('button', { name: /^HD-0001/ }).click();
    await page.getByRole('textbox', { name: 'Nội dung phản hồi' }).fill('Phản hồi chưa gửi');
    transferred = true;
    if (trigger !== 'messages') state.tickets = [];
    if (trigger !== 'send') {
      await page.evaluate(() => document.dispatchEvent(new Event('visibilitychange')));
    } else {
      await page.getByRole('button', { name: 'Gửi phản hồi' }).click();
    }
    await expect(page.getByRole('alert')).toContainText('Bạn không còn quyền truy cập phiếu này.');
    await expect(page.getByRole('heading', { name: 'Phiếu của tôi' })).toBeFocused();
    await expect(page.getByRole('heading', { name: 'Phiếu chuyển giao' })).toHaveCount(0);
    await expect(page.getByRole('textbox', { name: 'Nội dung phản hồi' })).toHaveCount(0);
  });
}

for (const status of [403, 404]) {
  test(`history-only HTTP ${status} keeps the authorized ticket open and can be retried`, async ({ page }) => {
    const state = await ticketRoutes(page, 'AGENT', [
      ticketFixture('1', { status: 'IN_PROGRESS', assignedAgentId: 'agent' }),
    ]);
    let historyUnavailable = false;
    state.handle = async (route, url) => {
      if (!historyUnavailable || !url.pathname.endsWith('/events')) return false;
      await fail(route, status, status === 403 ? 'FORBIDDEN' : 'RESOURCE_NOT_FOUND');
      return true;
    };
    await page.goto('/');
    await page.getByRole('button', { name: 'Phiếu của tôi' }).click();
    await page.getByRole('button', { name: /^HD-0001/ }).click();
    const draft = page.getByRole('textbox', { name: 'Nội dung phản hồi' });
    await draft.fill('Phản hồi chưa gửi');
    historyUnavailable = true;
    await page.evaluate(() => document.dispatchEvent(new Event('visibilitychange')));
    await expect(page.getByText(/Chưa tải được các mốc trạng thái/)).toBeVisible();
    await expect(draft).toHaveValue('Phản hồi chưa gửi');
    historyUnavailable = false;
    await page.getByRole('button', { name: 'Thử lại' }).click();
    await expect(draft).toHaveValue('Phản hồi chưa gửi');
    await expect(page.getByText(/Chưa tải được các mốc trạng thái/)).toHaveCount(0);
  });
}

test('a denied reply keeps the workspace open if ticket and message reads are authorized', async ({ page }) => {
  await ticketRoutes(page, 'AGENT', [
    ticketFixture('1', { status: 'IN_PROGRESS', assignedAgentId: 'agent' }),
  ]);
  await page.route('**/tickets/1/messages', route => route.request().method() === 'POST'
    ? fail(route, 404, 'RESOURCE_NOT_FOUND', 'Không tìm thấy dữ liệu gửi kèm.')
    : route.fallback());
  await page.goto('/');
  await page.getByRole('button', { name: 'Phiếu của tôi' }).click();
  await page.getByRole('button', { name: /^HD-0001/ }).click();
  const draft = page.getByRole('textbox', { name: 'Nội dung phản hồi' });
  await draft.fill('Phản hồi cần giữ sau lỗi.');
  await page.getByRole('button', { name: 'Gửi phản hồi' }).click();
  await expect(page.getByRole('alert')).toHaveText('Không tìm thấy dữ liệu gửi kèm.');
  await expect(draft).toHaveValue('Phản hồi cần giữ sau lỗi.');
});
