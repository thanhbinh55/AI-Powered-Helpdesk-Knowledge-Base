import { expect, test } from '@playwright/test';
import { fail, ticketFixture, ticketRoutes } from './fixture';

for (const trigger of ['refresh', 'send']) {
  test(`transfer returns the old agent to the queue after a denied ${trigger}`, async ({ page }) => {
    const state = await ticketRoutes(page, 'AGENT', [
      ticketFixture('1', { status: 'IN_PROGRESS', assignedAgentId: 'agent', subject: 'Phiếu chuyển giao' }),
    ]);
    let transferred = false;
    state.handle = async (route, url) => {
      if (!transferred || !url.pathname.startsWith('/api/v1/tickets/1')) return false;
      await fail(route, 404, 'RESOURCE_NOT_FOUND', 'Không tìm thấy phiếu.');
      return true;
    };
    await page.goto('/');
    await page.getByRole('button', { name: 'Phiếu của tôi' }).click();
    await page.getByRole('button', { name: /^HD-0001/ }).click();
    await page.getByRole('textbox', { name: 'Nội dung phản hồi' }).fill('Phản hồi chưa gửi');
    transferred = true;
    state.tickets = [];
    if (trigger === 'refresh') {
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
