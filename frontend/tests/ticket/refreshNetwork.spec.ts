import { expect, test } from '@playwright/test';
import { fail, ticketFixture, ticketRoutes } from './fixture';

for (const failure of ['request', 'refresh', 'retry']) {
  test(`a network failure on the ${failure} is localized and keeps the reply`, async ({ page }) => {
    await ticketRoutes(page, 'CUSTOMER', [ticketFixture('1', { status: 'IN_PROGRESS' })]);
    await page.goto('/');
    await page.getByRole('button', { name: /^HD-0001/ }).click();
    const draft = page.getByRole('textbox', { name: 'Nội dung phản hồi' });
    await draft.fill('Phản hồi cần gửi lại');
    if (failure === 'refresh') await page.route('**/auth/refresh', route => route.abort('failed'));
    let sends = 0;
    await page.route('**/tickets/1/messages', route => {
      if (route.request().method() !== 'POST') return route.fallback();
      return ++sends === 1 && failure !== 'request'
        ? fail(route, 401, 'UNAUTHORIZED') : route.abort('failed');
    });
    await page.getByRole('button', { name: 'Gửi phản hồi' }).click();
    await expect(page.getByRole('alert')).toHaveText('Không thể kết nối. Vui lòng thử lại.');
    await expect(draft).toHaveValue('Phản hồi cần gửi lại');
    expect(sends).toBe(failure === 'retry' ? 2 : 1);
  });
}
