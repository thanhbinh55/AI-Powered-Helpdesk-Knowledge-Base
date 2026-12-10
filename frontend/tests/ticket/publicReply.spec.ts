import { expect, test } from '@playwright/test';
import { openLedger, ticketRoutes } from './fixture';

test('an admin must assign an open ticket before replying and can still add an internal note', async ({ page }) => {
  await ticketRoutes(page, 'ADMIN');
  await openLedger(page);
  await page.getByRole('button', { name: /^HD-0001/ }).click();
  await expect(page.getByText('Phân công phiếu trước khi gửi phản hồi cho khách hàng.')).toBeVisible();
  await expect(page.getByRole('button', { name: 'Gửi phản hồi' })).toHaveCount(0);
  await page.getByRole('button', { name: 'Ghi chú nội bộ' }).click();
  await page.getByRole('textbox', { name: 'Nội dung ghi chú nội bộ' }).fill('Ghi chú trước khi phân công');
  await expect(page.getByRole('button', { name: 'Lưu ghi chú' })).toBeEnabled();
});
