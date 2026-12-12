import { expect, test } from '@playwright/test';
import { fail, openLedger, ticketFixture, ticketRoutes } from './fixture';

test('agent Phiếu chưa nhận & Phiếu của tôi use cursor infinite scroll with dedup and retry', async ({ page }) => {
  await page.setViewportSize({ width: 1366, height: 768 });
  const openTickets = Array.from({ length: 18 }, (_, index) =>
    ticketFixture(`o${index + 1}`, {
      ticketNumber: `HD-10${String(index + 1).padStart(2, '0')}`,
      subject: `Phiếu chờ tiếp nhận số ${index + 1}`,
      status: 'OPEN',
    }),
  );
  const myTickets = Array.from({ length: 15 }, (_, index) =>
    ticketFixture(`m${index + 1}`, {
      ticketNumber: `HD-20${String(index + 1).padStart(2, '0')}`,
      subject: `Phiếu đang phụ trách số ${index + 1}`,
      status: 'IN_PROGRESS',
      assignedAgentId: 'agent',
      assignedAgentName: 'Người kiểm thử',
    }),
  );
  const state = await ticketRoutes(page, 'AGENT', [...openTickets, ...myTickets]);
  let failOpenPage2 = true;

  state.handle = async (route, url) => {
    if (url.pathname !== '/api/v1/tickets/cursor') return false;
    const assignedTo = url.searchParams.get('assignedTo');
    const cursor = url.searchParams.get('cursor');
    const source = assignedTo === 'me' ? myTickets : openTickets;
    if (!cursor) {
      await route.fulfill({
        json: {
          data: source.slice(0, 12),
          page: { size: 12, hasNext: true, nextCursor: 'c2', totalElements: source.length },
        },
      });
      return true;
    }
    if (assignedTo !== 'me' && failOpenPage2) {
      await fail(route, 503, 'SERVICE_UNAVAILABLE', 'Lỗi tải thêm phiếu chờ');
      return true;
    }
    // Include 1 overlapping item from page 1 to verify client-side cursor deduplication.
    await route.fulfill({
      json: {
        data: [source[11], ...source.slice(12)],
        page: { size: 12, hasNext: false, nextCursor: null, totalElements: null },
      },
    });
    return true;
  };

  await page.goto('/');
  await expect(page.locator('.tk-row')).toHaveCount(12);
  const cursorCalls = (mine: boolean) =>
    state.calls.filter(c => c.url.pathname === '/api/v1/tickets/cursor' && (c.url.searchParams.get('assignedTo') === 'me') === mine);
  expect(cursorCalls(false)).toHaveLength(1);

  // Scroll the .tk-queue pane to trigger intersection observer lazy load.
  await page.locator('.tk-queue').evaluate(el => { el.scrollTop = el.scrollHeight; });
  await expect(page.getByRole('alert')).toContainText('Lỗi tải thêm phiếu chờ');
  await expect(page.locator('.tk-row')).toHaveCount(12);

  failOpenPage2 = false;
  await page.getByRole('button', { name: 'Thử lại', exact: true }).click();
  await expect(page.locator('.tk-row')).toHaveCount(18);
  await expect(page.getByText('Đã hiển thị tất cả 18 phiếu.')).toBeVisible();

  // Switch to Phiếu của tôi -> cursor feed resets cleanly and lazy-loads on scroll.
  await page.getByRole('button', { name: 'Phiếu của tôi' }).click();
  await expect(page.locator('.tk-row')).toHaveCount(12);
  await page.locator('.tk-queue').evaluate(el => { el.scrollTop = el.scrollHeight; });
  await expect(page.locator('.tk-row')).toHaveCount(15);
  await expect(page.getByText('Đã hiển thị tất cả 15 phiếu.')).toBeVisible();
  expect(cursorCalls(true).map(c => c.url.searchParams.get('cursor'))).toEqual([null, 'c2']);
});

for (const viewport of [{ width: 1366, height: 768 }, { width: 1440, height: 900 }]) {
  test(`admin Phiếu tiếp nhận fits 6 rows + numbered pagination cleanly in 1 view at ${viewport.width}x${viewport.height}`, async ({ page }) => {
    await page.setViewportSize(viewport);
    const tickets = Array.from({ length: 14 }, (_, index) =>
      ticketFixture(String(index + 1), {
        ticketNumber: `HD-00${String(index + 1).padStart(2, '0')}`,
        subject: `Tivi QLED 65 inch bị mất tiếng qua cổng HDMI eARC khi phát nội dung HDR số ${index + 1}`,
        category: 'Bảo hành',
        priority: index % 2 === 0 ? 'HIGH' : 'NORMAL',
        recommendedAgentId: index % 2 === 0 ? 'agent-1' : undefined,
        recommendedAgentName: index % 2 === 0 ? 'Trần Quốc Bảo' : undefined,
        assignedAgentId: index === 1 ? 'agent-2' : null,
        assignedAgentName: index === 1 ? 'Lý Gia Huy' : null,
        status: index === 1 ? 'IN_PROGRESS' : 'OPEN',
      }),
    );
    const state = await ticketRoutes(page, 'ADMIN', tickets);
    await openLedger(page);

    await expect(page.locator('.tk-ledger .tk-row')).toHaveCount(6);
    await expect(page.getByText('Hiển thị 1–6 trên 14 phiếu')).toBeVisible();
    const queue = page.locator('.tk-queue');
    await expect.poll(() => queue.evaluate(el => el.scrollHeight <= el.clientHeight)).toBe(true);
    await expect(queue.evaluate(el => el.scrollWidth <= el.clientWidth)).resolves.toBe(true);
    const footerBox = await page.locator('.cl-pagination').boundingBox();
    expect(footerBox).not.toBeNull();
    expect(footerBox!.y + footerBox!.height).toBeLessThanOrEqual(viewport.height);

    // Navigate via numbered page button & keyboard next button to last page.
    await page.getByRole('button', { name: 'Trang 2', exact: true }).click();
    await expect(page.getByText('Hiển thị 7–12 trên 14 phiếu')).toBeVisible();
    await expect(page.getByRole('button', { name: 'Trang 2', exact: true })).toHaveAttribute('aria-current', 'page');

    const next = page.getByRole('button', { name: 'Trang sau', exact: true });
    await next.focus();
    await page.keyboard.press('Enter');
    await expect(page.getByText('Hiển thị 13–14 trên 14 phiếu')).toBeVisible();
    await expect(page.getByRole('button', { name: 'Trang trước', exact: true })).toBeFocused();
    expect(state.calls.some(c => c.url.pathname === '/api/v1/tickets' && c.url.searchParams.get('size') === '6')).toBe(true);
  });
}
