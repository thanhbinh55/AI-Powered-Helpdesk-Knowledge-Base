import { expect, test } from '@playwright/test';
import { ticketRoutes } from './fixture';

for (const width of [1366, 390]) {
  test.describe(`staff ticket at ${width}px`, () => {
    test.use({ viewport: { width, height: width === 390 ? 844 : 768 } });

    test('the main landmark contains the active workspace', async ({ page }) => {
      await ticketRoutes(page, 'AGENT');
      await page.goto('/');
      const main = page.getByRole('main');
      await expect(main).toHaveCount(1);
      await expect(main.getByRole('heading', { name: 'Phiếu chưa nhận' })).toBeVisible();
      await main.getByRole('button', { name: /^HD-0001/ }).click();
      await expect(main).toHaveCount(1);
      await expect(main.getByRole('button', { name: 'Về danh sách' })).toBeVisible();
    });

    test('keyboard navigation enters the mobile workspace and restores the list row', async ({ page }) => {
      await ticketRoutes(page, 'AGENT');
      await page.goto('/');
      const row = page.getByRole('button', { name: /^HD-0001/ });
      await row.focus();
      await page.keyboard.press('Enter');
      const back = page.getByRole('button', { name: 'Về danh sách' });
      if (width === 390) await expect(back).toBeFocused();
      await back.focus();
      await page.keyboard.press('Enter');
      await expect(row).toBeFocused();
      await row.press('Enter');
      await expect(back).toBeVisible();
      await page.goBack();
      await expect(row).toBeFocused();
    });
  });
}
