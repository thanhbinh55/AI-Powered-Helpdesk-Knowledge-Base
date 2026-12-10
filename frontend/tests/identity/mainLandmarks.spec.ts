import { expect, test } from '@playwright/test';
import { ticketRoutes } from '../ticket/fixture';

for (const viewport of [{ width: 1366, height: 768 }, { width: 390, height: 844 }]) {
  test(`identity screens expose one main landmark at ${viewport.width}px`, async ({ page }) => {
    await page.setViewportSize(viewport);
    await page.route('**/api/v1/auth/refresh', route => route.fulfill({ status: 401 }));
    await page.goto('/');
    const main = page.getByRole('main');
    await expect(main).toHaveCount(1);
    await expect(main.getByRole('heading', { name: 'Đăng nhập', exact: true })).toBeVisible();
    await page.getByRole('button', { name: 'Đăng ký', exact: true }).click();
    await expect(main).toHaveCount(1);
    await expect(main.getByRole('heading', { name: 'Tạo tài khoản', exact: true })).toBeVisible();

    await ticketRoutes(page, 'CUSTOMER', []);
    await page.goto('/');
    await page.getByRole('button', { name: 'Hồ sơ', exact: true }).click();
    await expect(main).toHaveCount(1);
    await expect(main.getByRole('heading', { name: 'Hồ sơ của tôi' })).toBeVisible();
  });
}
