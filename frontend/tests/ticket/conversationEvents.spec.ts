import { expect, test } from '@playwright/test';
import { fail, payload, ticketFixture, ticketRoutes } from './fixture';

test('a failed staff timeline shows a retry while keeping messages visible', async ({ page }) => {
  const ticket = ticketFixture('1', { status: 'IN_PROGRESS', assignedAgentId: 'agent' });
  await ticketRoutes(page, 'AGENT', [ticket]);
  let unavailable = true;
  await page.route('**/tickets/1/events', route => unavailable ? fail(route, 500, 'INTERNAL_SERVER_ERROR')
    : payload(route, [{ id: 'event', eventType: 'CLAIMED', actorId: 'agent', createdAt: ticket.createdAt }]));
  await page.route('**/tickets/1/messages', route => payload(route, [{
    id: 'message', authorId: 'customer', authorRole: 'CUSTOMER', visibility: 'PUBLIC',
    body: 'Nội dung khách đã gửi', createdAt: ticket.createdAt,
  }]));
  await page.goto('/');
  await page.getByRole('button', { name: 'Phiếu của tôi' }).click();
  await page.getByRole('button', { name: /^HD-0001/ }).click();
  await expect(page.getByText('Nội dung khách đã gửi')).toBeVisible();
  await expect(page.getByText('Chưa tải được các mốc trạng thái.')).toBeVisible();
  unavailable = false;
  await page.getByRole('button', { name: 'Thử lại' }).click();
  await expect(page.getByText('Bạn nhận xử lý phiếu')).toBeVisible();
  await expect(page.getByText('Chưa tải được các mốc trạng thái.')).toHaveCount(0);
});
