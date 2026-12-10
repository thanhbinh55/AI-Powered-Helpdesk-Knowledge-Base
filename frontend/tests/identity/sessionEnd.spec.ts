import { expect, test } from '@playwright/test';
import { fail, ticketRoutes } from '../ticket/fixture';

test('a disabled account is signed out with the reason and its session revoked', async ({ page }) => {
  const state = await ticketRoutes(page, 'AGENT');
  state.handle = async (route, url) => {
    if (url.pathname !== '/api/v1/tickets') return false;
    await fail(route, 403, 'ACCOUNT_DISABLED', 'Tài khoản đã bị vô hiệu hóa');
    return true;
  };
  await page.goto('/');
  await expect(page.getByRole('button', { name: 'Đăng nhập', exact: true })).toBeVisible();
  await expect(page.getByRole('alert')).toHaveText('Tài khoản đã bị vô hiệu hóa. Vui lòng liên hệ Quản trị viên.');
  await expect.poll(() => state.calls.filter(call => call.url.pathname === '/api/v1/auth/logout').length).toBe(1);
});

test('a session that cannot be refreshed returns to login', async ({ page }) => {
  const state = await ticketRoutes(page, 'AGENT');
  await page.goto('/');
  await expect(page.getByText('Yêu cầu 2')).toBeVisible();
  await page.route('**/api/v1/auth/refresh', route => fail(route, 401, 'REFRESH_TOKEN_REVOKED'));
  state.handle = async (route, url) => {
    if (url.pathname !== '/api/v1/tickets') return false;
    await fail(route, 401, 'UNAUTHORIZED');
    return true;
  };
  await page.getByRole('button', { name: 'Phiếu của tôi' }).click();
  await expect(page.getByRole('button', { name: 'Đăng nhập', exact: true })).toBeVisible();
  await expect(page.getByRole('alert')).toHaveText('Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.');
});
