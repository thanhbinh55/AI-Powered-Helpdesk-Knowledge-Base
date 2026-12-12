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

test('refresh honors Retry-After without ending the session or resending a reply', async ({ page }) => {
  await ticketRoutes(page, 'CUSTOMER', [ticketFixture('1', { status: 'IN_PROGRESS' })]);
  await page.goto('/');
  await page.getByRole('button', { name: /^HD-0001/ }).click();
  const draft = page.getByRole('textbox', { name: 'Nội dung phản hồi' });
  await draft.fill('Nội dung cần giữ lại');
  let refreshes = 0;
  await page.route('**/auth/refresh', route => {
    refreshes++;
    return route.fulfill({ status: 429, headers: { 'Retry-After': '60' }, json: {
      error: { code: 'AUTH_RATE_LIMITED', message: 'Thử lại sau.' },
    } });
  });
  let sends = 0;
  await page.route('**/tickets/1/messages', route => {
    if (route.request().method() !== 'POST') return route.fallback();
    sends++;
    return fail(route, 401, 'TOKEN_EXPIRED');
  });

  const send = page.getByRole('button', { name: 'Gửi phản hồi' });
  await send.click();
  await expect(page.getByRole('alert')).toBeVisible();
  await send.click();
  await expect.poll(() => sends).toBe(2);
  expect(refreshes).toBe(1);
  await expect(draft).toHaveValue('Nội dung cần giữ lại');
});
