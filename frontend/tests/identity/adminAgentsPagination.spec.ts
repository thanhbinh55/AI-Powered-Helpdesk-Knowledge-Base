import { expect, test } from '@playwright/test';
import { ticketRoutes } from '../ticket/fixture';

const agents = Array.from({ length: 13 }, (_, index) => ({
  id: `agent-${index + 1}`,
  fullName: `Nhân viên hỗ trợ kỹ thuật số ${index + 1}`,
  email: `agent${index + 1}@clarune.test`,
  role: 'AGENT',
  enabled: index !== 12,
  locked: false,
  lockedUntil: null,
  createdAt: '2026-12-06T08:00:00Z',
  openTicketCount: (index * 3) % 11,
}));

for (const viewport of [{ width: 1366, height: 768 }, { width: 1440, height: 900 }]) {
  test(`admin Nhân viên renders 2 rows of 3 cards and numbered pagination in 1 view at ${viewport.width}x${viewport.height}`, async ({ page }) => {
    await page.setViewportSize(viewport);
    await ticketRoutes(page, 'ADMIN');
    const calls: URLSearchParams[] = [];

    await page.route('**/api/v1/admin/agents?**', route => {
      const query = new URL(route.request().url()).searchParams;
      calls.push(query);
      const q = (query.get('q') ?? '').trim().toLowerCase();
      const status = query.get('status') ?? 'ALL';
      const pageNum = Number(query.get('page') ?? 0);
      const size = Number(query.get('size') ?? 6);
      const filtered = agents.filter(agent => {
        const statusOk = status === 'ALL' || (status === 'ACTIVE' ? agent.enabled : !agent.enabled);
        const searchOk = !q || agent.fullName.toLowerCase().includes(q) || agent.email.toLowerCase().includes(q);
        return statusOk && searchOk;
      });
      const slice = filtered.slice(pageNum * size, (pageNum + 1) * size);
      return route.fulfill({
        json: {
          data: slice,
          page: {
            number: pageNum,
            size,
            totalElements: filtered.length,
            totalPages: filtered.length ? Math.ceil(filtered.length / size) : 0,
          },
        },
      });
    });

    await page.goto('/');
    await expect(page.getByText('Hiển thị 1–6 trên 13 nhân viên')).toBeVisible();
    await expect(page.getByText('THẺ NHÂN VIÊN')).toHaveCount(6);

    // Check 1-view no-scroll fit + 3x2 grid row arrangement.
    const main = page.locator('main');
    await expect.poll(() => main.evaluate(el => el.scrollHeight <= el.clientHeight)).toBe(true);
    await expect(main.evaluate(el => el.scrollWidth <= el.clientWidth)).resolves.toBe(true);

    const rows = await main.locator('.grid.lg\\:grid-cols-3 > div').evaluateAll(cards => {
      const topGroups = new Map<number, number>();
      for (const card of cards) {
        const top = Math.round(card.getBoundingClientRect().top);
        const matchedTop = [...topGroups.keys()].find(k => Math.abs(k - top) <= 10);
        const key = matchedTop ?? top;
        topGroups.set(key, (topGroups.get(key) ?? 0) + 1);
      }
      return [...topGroups.values()];
    });
    expect(rows).toEqual([3, 3]);

    const footerBox = await page.locator('.cl-pagination').boundingBox();
    expect(footerBox).not.toBeNull();
    expect(footerBox!.y + footerBox!.height).toBeLessThanOrEqual(viewport.height);

    // Navigate to page 2 and verify backend receives page=1&size=6.
    await page.getByRole('button', { name: 'Trang 2', exact: true }).click();
    await expect(page.getByText('Hiển thị 7–12 trên 13 nhân viên')).toBeVisible();
    expect(calls.some(p => p.get('page') === '1' && p.get('size') === '6')).toBe(true);

    // Search resets pagination to page 0 and sends q server-side after debounce.
    await page.getByRole('textbox', { name: 'Tìm theo tên hoặc email' }).fill('agent10');
    await expect(page.getByText('Hiển thị 1–1 trên 1 nhân viên')).toBeVisible();
    expect(calls.some(p => p.get('page') === '0' && p.get('q') === 'agent10')).toBe(true);
  });
}
