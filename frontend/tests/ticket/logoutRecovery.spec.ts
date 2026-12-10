import { expect, test } from '@playwright/test';
import { fail, ticketRoutes } from './fixture';

test('failed logout is disclosed and reload retries logout before restoring a session', async ({ page }) => {
  const state = await ticketRoutes(page, 'CUSTOMER');
  let logoutAttempts = 0;
  state.handle = async (route, url) => {
    if (!url.pathname.endsWith('/logout')) return false;
    if (++logoutAttempts === 1) await fail(route, 503, 'INTERNAL_SERVER_ERROR');
    else await route.fulfill({ status: 204 });
    return true;
  };
  await page.goto('/');
  await page.getByRole('button', { name: 'Đăng xuất' }).click();
  await expect(page.getByRole('alert')).toContainText('Chưa thể đăng xuất');
  await page.reload();
  await expect(page.getByRole('heading', { name: 'Đăng nhập' })).toBeVisible();
  expect(logoutAttempts).toBe(2);
});
