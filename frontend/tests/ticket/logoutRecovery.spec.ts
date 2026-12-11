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

test('a fresh tab retries pending logout and a successful login clears it', async ({ page, context }) => {
  await ticketRoutes(page, 'CUSTOMER');
  await page.route('**/auth/logout', route => route.abort());
  await page.goto('/');
  await page.getByRole('button', { name: 'Đăng xuất' }).click();
  await expect(page.getByRole('alert')).toContainText('Chưa thể đăng xuất');

  const next = await context.newPage();
  await ticketRoutes(next, 'CUSTOMER');
  let retries = 0;
  await next.route('**/auth/logout', route => {
    retries++;
    return route.abort();
  });
  await next.route('**/auth/login', route => route.fulfill({ json: {
    data: { accessToken: 'fixture-only', user: { id: 'customer', role: 'CUSTOMER', fullName: 'Khách kiểm thử' } },
  } }));
  await next.goto('/');
  await expect(next.getByRole('alert')).toContainText('Chưa thể đăng xuất');
  expect(retries).toBe(1);
  await next.getByLabel('Email').fill('fixture@example.test');
  await next.getByLabel('Mật khẩu', { exact: true }).fill('fixture-password');
  await next.getByRole('button', { name: 'Đăng nhập', exact: true }).click();
  await expect(next.getByRole('heading', { name: /Xin chào/ })).toBeVisible();
  await page.reload();
  await expect(page.getByRole('heading', { name: /Xin chào/ })).toBeVisible();
});

test('blocked web storage does not stop sign-in or sign-out', async ({ page }) => {
  await ticketRoutes(page, 'CUSTOMER');
  await page.addInitScript(() => {
    for (const name of ['localStorage', 'sessionStorage']) {
      Object.defineProperty(window, name, { get() { throw new DOMException('blocked', 'SecurityError'); } });
    }
  });
  await page.route('**/auth/refresh', route => fail(route, 401, 'UNAUTHENTICATED'));
  await page.route('**/auth/login', route => route.fulfill({ json: {
    data: { accessToken: 'fixture-only', user: { id: 'customer', role: 'CUSTOMER', fullName: 'Khách kiểm thử' } },
  } }));
  await page.route('**/auth/logout', route => route.fulfill({ status: 204 }));
  await page.goto('/');
  await page.getByLabel('Email').fill('fixture@example.test');
  await page.getByLabel('Mật khẩu', { exact: true }).fill('fixture-password');
  await page.getByRole('button', { name: 'Đăng nhập', exact: true }).click();
  await expect(page.getByRole('heading', { name: /Xin chào/ })).toBeVisible();
  await page.getByRole('button', { name: 'Đăng xuất' }).click();
  await expect(page.getByRole('heading', { name: 'Đăng nhập' })).toBeVisible();
});
