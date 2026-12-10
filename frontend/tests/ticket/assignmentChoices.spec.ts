import { expect, test } from '@playwright/test';
import { openLedger, ticketRoutes } from './fixture';

test('the assignment roster identifies employees who share a name and workload', async ({ page }) => {
  await ticketRoutes(page, 'ADMIN');
  await page.route('**/admin/agents?status=ACTIVE&**', route => route.fulfill({
    json: { data: ['first', 'second'].map(id => ({
      id, fullName: 'Nguyễn Minh Anh', email: `${id}@example.test`, enabled: true, openTicketCount: 2,
    })), page: { number: 0, totalPages: 1 } },
  }));
  await openLedger(page);
  await page.getByRole('button', { name: 'Phân công HD-0001' }).click();
  const dialog = page.getByRole('dialog', { name: 'Phiếu phân công' });
  await expect(dialog.getByRole('radio', { name: /Nguyễn Minh Anh.*first@example.test/ })).toBeVisible();
  await dialog.getByRole('radio', { name: /Nguyễn Minh Anh.*second@example.test/ }).check();
  await expect(dialog.getByRole('radio', { name: /second@example.test/ })).toBeChecked();
});
