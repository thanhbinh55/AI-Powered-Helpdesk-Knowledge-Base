import { expect, test } from '@playwright/test';
import { formatTime } from '../../src/lib/formatTime';
import type { AISuggestionDto } from '../../src/types/api';
import { capture, payload, ticketFixture, ticketRoutes } from './fixture';

for (const viewport of [{ width: 1366, height: 768 }, { width: 390, height: 844 }]) {
  test(`AI history identifies both requesters at ${viewport.width}px`, async ({ page }) => {
    await page.setViewportSize(viewport);
    const ticket = ticketFixture('1', { status: 'IN_PROGRESS', assignedAgentId: 'agent' });
    const newer: AISuggestionDto = {
      id: 'newer', ticketId: ticket.id, requestedBy: 'agent', requesterName: 'Nguyễn Nhân Viên',
      status: 'GENERATED', suggestedText: 'Kiểm tra cáp HDMI.', promptVersion: 'test',
      createdAt: '2026-12-06T09:00:00Z', citations: [],
    };
    const older: AISuggestionDto = {
      ...newer, id: 'older', requestedBy: 'previous-agent', requesterName: 'Trần Nhân Viên',
      status: 'FAILED', suggestedText: null, createdAt: '2026-12-06T08:00:00Z',
    };
    const state = await ticketRoutes(page, 'AGENT', [ticket]);
    state.handle = async (route, url) => {
      if (!url.pathname.endsWith('/ai-suggestions')) return false;
      await payload(route, [newer, older]);
      return true;
    };
    await page.goto('/');
    const menu = page.getByRole('button', { name: 'Mở menu', exact: true });
    const myTickets = page.getByRole('button', { name: 'Phiếu của tôi', exact: true });
    await expect(menu.or(myTickets).first()).toBeVisible();
    if (await menu.isVisible()) await menu.click();
    await myTickets.click();
    await page.getByRole('button', { name: new RegExp(ticket.ticketNumber) }).click();
    const assistant = page.getByRole('dialog', { name: 'Trợ lý AI', exact: true });
    if (!(await assistant.isVisible())) await page.getByRole('button', { name: 'Trợ lý AI', exact: true }).click();
    await assistant.getByRole('button', { name: 'Lịch sử (2)', exact: true }).click();

    const history = page.getByRole('dialog', { name: 'Lịch sử gợi ý AI', exact: true });
    const rows = history.getByRole('listitem');
    await expect(rows).toHaveCount(2);
    await expect(rows.first()).toContainText(newer.requesterName!);
    await expect(rows.first()).toContainText(formatTime(newer.createdAt));
    await expect(rows.last()).toContainText(older.requesterName!);
    await expect(rows.last()).toContainText(formatTime(older.createdAt));
    await capture(page, 'ai-history-requesters', viewport.width);

    await rows.last().getByRole('button').click();
    await expect(assistant.getByText(`Người yêu cầu: ${older.requesterName}`, { exact: true })).toBeVisible();
    await expect(assistant.getByText(formatTime(older.createdAt), { exact: true })).toBeVisible();
  });
}
