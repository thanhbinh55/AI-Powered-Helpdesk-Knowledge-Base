import { expect, test } from '@playwright/test';
import type { Page } from '@playwright/test';
import { ticketFixture, ticketRoutes } from './fixture';

async function paginatedCustomer(page: Page) {
  const tickets = [ticketFixture('1', { subject: 'Bảo hành TV trang một' }), ticketFixture('2', { subject: 'Bảo hành TV trang hai' })];
  await ticketRoutes(page, 'CUSTOMER', tickets);
  let gate: Promise<void> | undefined;
  await page.route('**/tickets?**', async route => {
    const query = new URL(route.request().url()).searchParams;
    if (query.get('size') !== '12') return route.fallback();
    const number = Number(query.get('page'));
    const matches = query.get('q') !== 'Không có kết quả';
    await gate;
    return route.fulfill({ json: {
      data: matches ? [tickets[number]] : [],
      page: { number, totalPages: matches ? 2 : 0, totalElements: matches ? tickets.length : 0 },
    } });
  });
  await page.goto('/');
  const search = page.getByRole('searchbox', { name: 'Tìm yêu cầu' });
  await search.fill('Bảo hành TV');
  await page.getByRole('button', { name: 'Sau', exact: true }).click();
  await expect(page.getByRole('button', { name: /^HD-0002/ })).toBeVisible();
  return {
    search,
    pause() {
      let resume!: () => void;
      gate = new Promise<void>(resolve => { resume = resolve; });
      return resume;
    },
  };
}

test('returning from a customer ticket restores the search, page and previous result', async ({ page }) => {
  const { search } = await paginatedCustomer(page);
  const result = page.getByRole('button', { name: /^HD-0002/ });
  await result.click();
  await page.getByRole('button', { name: 'Về danh sách' }).click();
  await expect(search).toHaveValue('Bảo hành TV');
  await expect(page.getByText('Trang 2 / 2')).toBeVisible();
  await expect(result).toBeFocused();
});

test('pending customer list updates disable stale rows and label the page on screen', async ({ page }) => {
  const { search, pause } = await paginatedCustomer(page);
  const resume = pause();
  await page.getByRole('button', { name: 'Trước', exact: true }).click();
  try {
    await expect(page.getByRole('status')).toHaveText('Đang tải danh sách…', { timeout: 2000 });
    await expect(page.getByRole('status')).toBeVisible();
    await expect(page.getByText('Trang 2 / 2')).toBeVisible();
    await expect(page.getByRole('button', { name: /^HD-0002/ })).toBeDisabled();
  } finally { resume(); }
  await expect(page.getByRole('button', { name: /^HD-0001/ })).toBeEnabled();
  const finishSearch = pause();
  await search.fill('Không có kết quả');
  try {
    await expect(page.getByRole('button', { name: /^HD-0001/ })).toBeDisabled();
  } finally { finishSearch(); }
  await expect(page.getByText('Không có phiếu phù hợp với bộ lọc.')).toBeVisible();
});

test('keyboard pagination keeps focus on an available control at the last page', async ({ page }) => {
  await paginatedCustomer(page);
  await page.getByRole('button', { name: 'Trước', exact: true }).click();
  const next = page.getByRole('button', { name: 'Sau', exact: true });
  await expect(next).toBeEnabled();
  await next.focus();
  await page.keyboard.press('Enter');
  await expect(page.getByText('Trang 2 / 2')).toBeVisible();
  await expect(page.getByRole('button', { name: 'Trước', exact: true })).toBeFocused();
});

test.describe('customer browser history on mobile', () => {
  test.use({ viewport: { width: 390, height: 844 } });
  test('Back after Forward restores the same row and scroll again', async ({ page }) => {
    await ticketRoutes(page, 'CUSTOMER', Array.from({ length: 12 }, (_, i) =>
      ticketFixture(String(i + 1), { subject: `Yêu cầu hỗ trợ kiểm thử dài số ${i + 1}` })));
    await page.goto('/');
    const row = page.getByRole('button', { name: /^HD-00012/ });
    await expect(row).toBeVisible();
    await page.evaluate(async () => { await document.fonts.ready; });
    await row.scrollIntoViewIfNeeded();
    await row.focus();
    const scroll = () => page.locator('.shell').evaluate(el => el.scrollTop);
    const before = await scroll();
    expect(before).toBeGreaterThan(0);
    await row.press('Enter');
    const reply = page.getByRole('textbox', { name: 'Nội dung phản hồi' });
    for (let i = 0; i < 2; i++) {
      await expect(reply).toBeVisible();
      await page.goBack();
      await expect(row).toBeFocused();
      expect(await scroll()).toBe(before);
      if (i === 0) await page.goForward();
    }
  });
});

test('returning to the customer list revalidates status and pauses hidden polling', async ({ page }) => {
  const ticket = ticketFixture('1', { status: 'IN_PROGRESS' });
  const state = await ticketRoutes(page, 'CUSTOMER', [ticket]);
  let release!: () => void;
  const delayed = new Promise<void>(resolve => { release = resolve; });
  const listCalls = () => state.calls.filter(call => call.url.pathname === '/api/v1/tickets').length;
  await page.goto('/');
  const row = page.getByRole('button', { name: /^HD-0001/ });
  await expect(row).toContainText('Đang xử lý');
  await row.click();
  await expect(page.getByRole('textbox', { name: 'Nội dung phản hồi' })).toBeVisible();
  state.tickets = [{ ...ticket, status: 'WAITING_CUSTOMER' }];
  let listRequestsWhileHidden = 0;
  const requested = page.waitForRequest(request => request.url().endsWith('/tickets/1/messages'));
  state.handle = async (route, url) => {
    if (url.pathname !== '/api/v1/tickets') return false;
    listRequestsWhileHidden++;
    await delayed;
    return false;
  };
  const before = listCalls();
  await page.evaluate(() => document.dispatchEvent(new Event('visibilitychange')));
  await requested;
  try {
    expect(listCalls()).toBe(before);
    await page.getByRole('button', { name: 'Về danh sách' }).click();
    await expect(page.getByRole('status').filter({ hasText: 'Đang tải danh sách…' })).toBeVisible();
    await expect.poll(() => listRequestsWhileHidden).toBe(3);
  } finally { release(); }
  await expect(row).toContainText('Nhân viên cần bạn bổ sung thông tin');
});
