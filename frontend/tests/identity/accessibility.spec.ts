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

test('sample ticket labels meet text contrast on login and registration', async ({ page }) => {
  await page.setViewportSize({ width: 1366, height: 768 });
  await page.route('**/api/v1/auth/refresh', route => route.fulfill({ status: 401 }));
  await page.goto('/');
  const label = page.getByText('PHIẾU MẪU', { exact: true });
  const contrast = () => label.evaluate(element => {
    const luminance = (color: string) => color.match(/[\d.]+/g)!.slice(0, 3).map(Number)
      .map(value => value / 255)
      .map(channel => channel <= 0.04045 ? channel / 12.92 : ((channel + 0.055) / 1.055) ** 2.4)
      .reduce((sum, channel, index) => sum + channel * [0.2126, 0.7152, 0.0722][index], 0);
    let background = element;
    while (background.parentElement && getComputedStyle(background).backgroundColor === 'rgba(0, 0, 0, 0)') {
      background = background.parentElement;
    }
    const colors = [luminance(getComputedStyle(element).color), luminance(getComputedStyle(background).backgroundColor)];
    return (Math.max(...colors) + 0.05) / (Math.min(...colors) + 0.05);
  });

  await expect(label).toBeVisible();
  expect(await contrast()).toBeGreaterThanOrEqual(4.5);
  await page.getByRole('button', { name: 'Đăng ký', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Tạo tài khoản', exact: true })).toBeVisible();
  expect(await contrast()).toBeGreaterThanOrEqual(4.5);
});

test('registration card top offset matches login card on desktop', async ({ page }) => {
  await page.setViewportSize({ width: 1366, height: 768 });
  await page.route('**/api/v1/auth/refresh', route => route.fulfill({ status: 401 }));
  await page.goto('/');

  const topOffset = (kicker: string) => page.getByText(kicker, { exact: true }).evaluate(element => {
    const card = element.closest('.z-10');
    return element.getBoundingClientRect().top - card!.getBoundingClientRect().top;
  });

  const loginOffset = await topOffset('PHIẾU ĐĂNG NHẬP');
  await page.getByRole('button', { name: 'Đăng ký', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Tạo tài khoản', exact: true })).toBeVisible();
  const registerOffset = await topOffset('PHIẾU ĐĂNG KÝ');

  expect(loginOffset).toBeLessThanOrEqual(48);
  expect(registerOffset).toBeLessThanOrEqual(48);
  expect(Math.abs(registerOffset - loginOffset)).toBeLessThanOrEqual(4);
});
