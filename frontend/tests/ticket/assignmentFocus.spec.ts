import { expect, test } from '@playwright/test';
import { openLedger, ticketFixture, ticketRoutes } from './fixture';

test('Escape from a ledger transfer restores focus to the detail transfer button', async ({ page }) => {
  await ticketRoutes(page, 'ADMIN', [ticketFixture('1', { status: 'IN_PROGRESS', assignedAgentId: 'agent' })]);
  await openLedger(page);
  const trigger = page.getByRole('button', { name: 'Phân công HD-0001' });
  await trigger.focus();
  await page.keyboard.press('Enter');
  await expect(page.getByRole('dialog', { name: 'Phiếu phân công' })).toBeVisible();
  await page.keyboard.press('Escape');
  await expect(page.getByRole('button', { name: 'Chuyển người phụ trách' })).toBeFocused();
});
