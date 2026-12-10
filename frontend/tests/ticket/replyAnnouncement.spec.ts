import { expect, test } from '@playwright/test';
import { payload, ticketFixture, ticketRoutes } from './fixture';

for (const role of ['AGENT', 'CUSTOMER'] as const) {
  test(`${role} reply announces pending and successful sends`, async ({ page }) => {
    await ticketRoutes(page, role, [ticketFixture('1', { status: 'IN_PROGRESS', assignedAgentId: 'agent' })]);
    let complete!: () => void;
    const gate = new Promise<void>(resolve => { complete = resolve; });
    await page.route('**/tickets/1/messages', async route => {
      if (route.request().method() !== 'POST') return route.fallback();
      await gate;
      return payload(route, {}, 201);
    });
    await page.goto('/');
    if (role === 'AGENT') await page.getByRole('button', { name: 'Phiếu của tôi' }).click();
    await page.getByRole('button', { name: /^HD-0001/ }).click();
    await page.getByRole('textbox', { name: 'Nội dung phản hồi' }).fill('Phản hồi kiểm thử');
    await page.getByRole('button', { name: 'Gửi phản hồi' }).click();
    try {
      await expect(page.getByRole('status').filter({ hasText: 'Đang gửi phản hồi…' })).toHaveCount(1);
    } finally { complete(); }
    await expect(page.getByRole('status').filter({ hasText: 'Đã gửi phản hồi.' })).toHaveCount(1);
  });
}
