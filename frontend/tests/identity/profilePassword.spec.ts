import { expect, test } from '@playwright/test';
import { ticketRoutes } from '../ticket/fixture';

test('profile rejects seven characters, accepts eight and returns to login', async ({ page }) => {
  await ticketRoutes(page, 'CUSTOMER', []);
  const changes: string[] = [];
  await page.route('**/api/v1/users/me/password', route => {
    expect(route.request().method()).toBe('PUT');
    changes.push(route.request().postDataJSON().newPassword);
    return route.fulfill({ status: 204 });
  });
  await page.route('**/api/v1/auth/logout', route => route.fulfill({ status: 204 }));
  await page.goto('/');
  await page.getByRole('button', { name: 'Hồ sơ', exact: true }).click();
  await page.getByLabel('Mật khẩu hiện tại').fill('Existing1!');
  const password = page.getByLabel('Mật khẩu mới', { exact: true });
  await expect(password).toHaveAttribute('placeholder', 'Tối thiểu 8 ký tự');
  for (const value of ['Abc123!', 'Abc123!x']) {
    await password.fill(value);
    await page.getByLabel('Nhập lại mật khẩu mới').fill(value);
    await page.getByRole('button', { name: 'Đổi mật khẩu' }).click();
    if (value.length === 7) {
      await expect(page.getByText('Mật khẩu phải có ít nhất 8 ký tự.')).toBeVisible();
      expect(changes).toEqual([]);
    }
  }
  await expect(page.getByRole('button', { name: 'Đăng nhập', exact: true })).toBeVisible();
  await expect(page.getByRole('status')).toContainText('Đã đổi mật khẩu thành công');
  expect(changes).toEqual(['Abc123!x']);
});
