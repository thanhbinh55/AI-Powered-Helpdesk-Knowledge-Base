import { expect, test } from '@playwright/test';
import { fail, payload, ticketRoutes } from '../ticket/fixture';

const isTicketListPath = (pathname: string) => pathname === '/api/v1/tickets' || pathname === '/api/v1/tickets/cursor';

test('a disabled account is signed out with the reason and its session revoked', async ({ page }) => {
  const state = await ticketRoutes(page, 'AGENT');
  state.handle = async (route, url) => {
    if (!isTicketListPath(url.pathname)) return false;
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
    if (!isTicketListPath(url.pathname)) return false;
    await fail(route, 401, 'UNAUTHORIZED');
    return true;
  };
  await page.getByRole('button', { name: 'Phiếu của tôi' }).click();
  await expect(page.getByRole('button', { name: 'Đăng nhập', exact: true })).toBeVisible();
  await expect(page.getByRole('alert')).toHaveText('Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.');
});

test('a late logout response cannot take down the next session', async ({ page }) => {
  const state = await ticketRoutes(page, 'AGENT');
  const user = { id: 'agent', email: 'fixture@example.test', fullName: 'Người kiểm thử', role: 'AGENT', enabled: true, createdAt: '2026-12-06T08:00:00Z' };
  // Stands in for the refresh cookie: login sets it, the logout response clears it.
  let hasCookie = true;
  let releaseLogout = () => {};
  const logoutHeld = new Promise<void>(resolve => { releaseLogout = resolve; });
  const tokens: (string | undefined)[] = [];
  await page.route('**/api/v1/auth/refresh', route => hasCookie
    ? payload(route, { accessToken: 'old-token', expiresInSeconds: 900, user })
    : fail(route, 401, 'REFRESH_TOKEN_REVOKED'));
  await page.route('**/api/v1/auth/logout', async route => {
    await logoutHeld;
    hasCookie = false;
    await route.fulfill({ status: 204 });
  });
  await page.route('**/api/v1/auth/login', route => {
    hasCookie = true;
    return payload(route, { accessToken: 'new-token', expiresInSeconds: 900, user });
  });
  let disabled = true;
  state.handle = async (route, url) => {
    if (!isTicketListPath(url.pathname)) return false;
    tokens.push(route.request().headers().authorization);
    if (!disabled) return false;
    await fail(route, 403, 'ACCOUNT_DISABLED');
    return true;
  };

  await page.goto('/');
  await expect.poll(() => tokens.length).toBeGreaterThan(0);
  await expect(page.getByRole('status', { name: 'Đang mở Clarune' })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Đăng nhập', exact: true })).toHaveCount(0);
  disabled = false;
  releaseLogout();

  await page.locator('#login-email').fill(user.email);
  await page.locator('#login-password').fill('Mat-khau-123');
  await page.getByRole('button', { name: 'Đăng nhập', exact: true }).click();
  await expect(page.getByText('Yêu cầu 2')).toBeVisible();
  expect(tokens.at(-1)).toBe('Bearer new-token');
  await page.reload();
  await expect(page.getByText('Yêu cầu 2')).toBeVisible();
});

test('a logout that never answers still reaches the login form', async ({ page }) => {
  const state = await ticketRoutes(page, 'AGENT');
  await page.route('**/api/v1/auth/logout', () => {});
  state.handle = async (route, url) => {
    if (!isTicketListPath(url.pathname)) return false;
    await fail(route, 403, 'ACCOUNT_DISABLED');
    return true;
  };
  await page.goto('/');
  await expect(page.getByRole('button', { name: 'Đăng nhập', exact: true })).toBeVisible({ timeout: 15_000 });
});

test('a temporary refresh service failure retains the signed-in workspace', async ({ page }) => {
  const state = await ticketRoutes(page, 'AGENT');
  await page.goto('/');
  await expect(page.getByText('Yêu cầu 2')).toBeVisible();

  let refreshUnavailable = true;
  let recoveringTicketRequests = 0;
  await page.route('**/api/v1/auth/refresh', route => refreshUnavailable
    ? fail(route, 503, 'SERVICE_UNAVAILABLE') : route.fallback());
  state.handle = async (route, url) => {
    if (!isTicketListPath(url.pathname)) return false;
    if (!refreshUnavailable && ++recoveringTicketRequests > 1) return false;
    await fail(route, 401, 'UNAUTHORIZED');
    return true;
  };
  const refreshed = page.waitForResponse(response => response.url().endsWith('/api/v1/auth/refresh') && response.status() === 503);
  await page.getByRole('button', { name: 'Phiếu của tôi' }).click();
  await refreshed;
  await expect(page.getByRole('alert')).toBeVisible();
  await expect(page.getByRole('button', { name: 'Đăng nhập', exact: true })).toHaveCount(0);
  expect(state.calls.filter(call => call.url.pathname === '/api/v1/auth/logout')).toHaveLength(0);

  refreshUnavailable = false;
  await page.getByRole('button', { name: 'Thử lại' }).click();
  await expect(page.getByText('Yêu cầu 2')).toBeVisible();
  expect(recoveringTicketRequests).toBe(2);
});

test('manual and automatic sign-out wait for the same logout request', async ({ page }) => {
  const state = await ticketRoutes(page, 'AGENT');
  let releaseLogout = () => {};
  const logoutHeld = new Promise<void>(resolve => { releaseLogout = resolve; });
  let logoutRequests = 0;
  await page.route('**/api/v1/auth/logout', async route => {
    logoutRequests++;
    await logoutHeld;
    await route.fulfill({ status: 204 });
  });

  await page.goto('/');
  await expect(page.getByText('Yêu cầu 2')).toBeVisible();
  await page.getByRole('button', { name: 'Đăng xuất' }).click();
  await expect.poll(() => logoutRequests).toBe(1);

  state.handle = async (route, url) => {
    if (!isTicketListPath(url.pathname)) return false;
    await fail(route, 403, 'ACCOUNT_DISABLED');
    return true;
  };
  await page.getByRole('button', { name: 'Phiếu của tôi' }).click();
  await expect(page.getByRole('status', { name: 'Đang mở Clarune' })).toBeVisible();
  releaseLogout();
  await expect(page.getByRole('button', { name: 'Đăng nhập', exact: true })).toBeVisible();
  expect(logoutRequests).toBe(1);
});
