import { expect, test } from '@playwright/test';
import { ticketFixture, ticketRoutes } from './fixture';

test('Escape closes the docked copilot with focus in the staff rail', async ({ page }) => {
  await page.setViewportSize({ width: 1366, height: 768 });
  await ticketRoutes(page, 'AGENT', [ticketFixture('1', { status: 'IN_PROGRESS', assignedAgentId: 'agent' })]);
  await page.goto('/');
  await page.getByRole('button', { name: 'Phiếu của tôi' }).click();
  await page.getByRole('button', { name: /^HD-0001/ }).click();
  const trigger = page.getByRole('button', { name: 'Trợ lý AI' });
  await trigger.click();
  const panel = page.getByRole('dialog', { name: 'Trợ lý AI' });
  await expect(panel).toBeVisible();
  await page.getByRole('button', { name: 'Phiếu chưa nhận' }).focus();
  await page.keyboard.press('Escape');
  await expect(panel).toBeHidden();
  await expect(trigger).toBeFocused();
});
