import { expect, Page, test } from '@playwright/test';
import { capture, fail, longAgent, longCategory, longSubject, openLedger, payload, ticketFixture, ticketRoutes } from './fixture';

const row = (page: Page, id: string) => page.locator('.tk-row').filter({ hasText: `HD-000${id}` });
const detail = (page: Page) => page.locator('.tk-slip');
const routing = (page: Page) => page.locator('.tk-slip-routing');
const quickAssign = `Gán ngay cho ${longAgent}`;
const assignmentError = 'Hãy chọn nhân viên hỗ trợ đang hoạt động.';
const assistant = (page: Page) => page.getByRole('dialog', { name: 'Trợ lý AI', exact: true });

async function openAssistant(page: Page) {
  if (!(await assistant(page).isVisible())) await page.getByRole('button', { name: 'Trợ lý AI', exact: true }).click();
}

for (const width of [390, 1366]) {
  test(`AI summary survives closing and history, retains text on error, and stays with its ticket at ${width}px`, async ({ page }) => {
    await page.setViewportSize({ width, height: 900 });
    const fixture = await ticketRoutes(page, 'ADMIN');
    let attempts = 0;
    let release = () => {};
    let gate = new Promise<void>(resolve => { release = resolve; });
    fixture.handle = async (route, url) => {
      if (!url.pathname.endsWith('/ai-summary')) return false;
      const attempt = ++attempts;
      if (attempt !== 2) await gate;
      if (attempt === 2) await fail(route, 500, 'INTERNAL_SERVER_ERROR');
      else await payload(route, {
        summary: attempt === 1 ? 'Khách báo tivi mất tiếng khi dùng HDMI.' : 'Kết quả muộn của phiếu trước.',
        keyPoints: ['Lỗi xảy ra sau khi cập nhật phần mềm của tivi và đầu phát.', 'Khách đã thử đặt lại đầu ra âm thanh nhưng loa ngoài vẫn không có tiếng.',
          'Tivi vẫn phát tiếng bình thường khi xem nội dung từ ứng dụng cài sẵn.'],
        nextAction: 'Hỏi khách về model tivi và đầu phát.',
      });
      return true;
    };
    await openLedger(page);
    await row(page, '1').click();
    await openAssistant(page);
    const panel = assistant(page);
    expect(await panel.evaluate(element => element.matches(':modal'))).toBe(width < 1280);
    await expect(panel.getByRole('heading', { name: 'Tóm tắt hội thoại AI' })).toBeVisible();
    await capture(page, 'staff-summary-idle', width);
    await panel.getByRole('button', { name: 'Tạo tóm tắt', exact: true }).click();
    await expect(panel.getByRole('status')).toContainText('Đang tạo tóm tắt');
    await expect(panel.getByRole('button', { name: 'Tạo tóm tắt', exact: true })).toBeDisabled();
    await capture(page, 'staff-summary-loading', width);
    release();
    const summary = panel.getByRole('region', { name: 'Nội dung tóm tắt' });
    await expect(summary).toContainText('Khách báo tivi mất tiếng khi dùng HDMI.');
    await expect(summary.getByRole('listitem')).toHaveCount(3);
    await expect(summary.getByRole('heading', { name: 'Bước tiếp theo' })).toBeVisible();
    await expect(summary).toContainText('Hỏi khách về model tivi và đầu phát.');
    await expect(panel.getByRole('button', { name: 'Cập nhật tóm tắt' })).toHaveText('Cập nhật');
    expect(await summary.evaluate(element => element.scrollHeight <= element.clientHeight)).toBe(true);
    await capture(page, 'staff-summary-result', width);

    await panel.getByRole('button', { name: 'Cập nhật tóm tắt' }).click();
    await expect(panel.getByRole('alert')).toContainText('Chưa tạo được tóm tắt.');
    await expect(summary).toContainText('Khách báo tivi mất tiếng khi dùng HDMI.');
    await capture(page, 'staff-summary-refresh-error', width);
    await panel.getByRole('button', { name: /^Lịch sử/ }).click();
    await expect(page.getByRole('dialog', { name: 'Lịch sử gợi ý AI' })).toBeVisible();
    await expect(page.getByRole('heading', { name: 'Tóm tắt hội thoại AI' })).toHaveCount(0);
    await capture(page, 'staff-summary-hidden-in-history', width);
    await page.getByRole('button', { name: 'Quay lại trợ lý' }).click();
    await panel.getByRole('button', { name: 'Đóng trợ lý AI' }).click();
    await page.getByRole('button', { name: 'Lịch sử yêu cầu' }).click();
    await page.getByRole('button', { name: 'Hội thoại', exact: true }).click();
    await openAssistant(page);
    await expect(summary).toContainText('Khách báo tivi mất tiếng khi dùng HDMI.');

    gate = new Promise<void>(resolve => { release = resolve; });
    await panel.getByRole('button', { name: 'Thử lại', exact: true }).click();
    await expect.poll(() => attempts).toBe(3);
    await panel.getByRole('button', { name: 'Đóng trợ lý AI' }).click();
    await page.getByRole('button', { name: 'Về danh sách' }).click();
    await row(page, '2').click();
    await openAssistant(page);
    const response = page.waitForResponse(response => response.url().endsWith('/1/ai-summary'));
    release();
    await response;
    await expect(assistant(page).getByRole('button', { name: 'Tạo tóm tắt', exact: true })).toBeEnabled();
    await expect(assistant(page).getByRole('region', { name: 'Nội dung tóm tắt' })).toHaveCount(0);
  });

  test(`quick assignment reloads the list, sends the current version, and handles conflicts at ${width}px`, async ({ page }) => {
    await page.setViewportSize({ width, height: 900 });
    const fixture = await ticketRoutes(page, 'ADMIN');
    let attempt = 0;
    let release = () => {};
    const gate = new Promise<void>(resolve => { release = resolve; });
    fixture.handle = async (route, url) => {
      if (!url.pathname.endsWith('/assignment')) return false;
      if (++attempt === 1) {
        await gate;
        await fail(route, 400, 'VALIDATION_FAILED', assignmentError);
        return true;
      }
      if (attempt !== 2) return false;
      fixture.tickets[0].version++;
      await fail(route, 409, 'TICKET_VERSION_CONFLICT');
      return true;
    };
    const assignments = () => fixture.calls.filter(call => call.url.pathname.endsWith('/assignment'))
      .map(call => ({ method: call.method, body: JSON.parse(call.body!) }));
    await openLedger(page);
    const queue = page.locator('.tk-queue');
    await expect(row(page, '1')).toContainText('Ưu tiên cao');
    await expect(row(page, '1').locator('.tk-row-agent')).toContainText(`Gợi ý: ${longAgent}`);
    await expect(row(page, '2')).not.toContainText('Ưu tiên');
    await expect(queue.getByRole('button', { name: 'Phân công HD-0001' })).toBeVisible();
    await capture(page, 'staff-ledger-classification', width);
    const assign = queue.getByRole('button', { name: quickAssign, exact: true });
    await expect(assign).toHaveText('Gán ngay');
    await assign.click();
    await expect(assign).toBeDisabled();
    await expect(assign).toHaveText('Đang gán…');
    await capture(page, 'staff-ledger-assignment-loading', width);
    release();
    await expect(queue.getByRole('alert')).toHaveText(assignmentError);
    await capture(page, 'staff-ledger-assignment-error', width);
    await queue.getByRole('button', { name: quickAssign }).click();
    await expect(queue.getByRole('alert')).toContainText('Phiếu vừa được cập nhật.');
    await expect(queue.getByRole('button', { name: quickAssign })).toBeEnabled();
    await capture(page, 'staff-ledger-assignment-conflict', width);
    await queue.getByRole('button', { name: quickAssign }).click();
    await expect(row(page, '1')).toContainText('Đang xử lý');
    await expect(queue.getByRole('button', { name: quickAssign })).toHaveCount(0);
    await expect(detail(page)).toHaveCount(0);
    expect(assignments()).toEqual([
      { method: 'PATCH', body: { assignedAgentId: 'agent', version: 7 } },
      { method: 'PATCH', body: { assignedAgentId: 'agent', version: 7 } },
      { method: 'PATCH', body: { assignedAgentId: 'agent', version: 8 } },
    ]);
    await capture(page, 'staff-ledger-assigned', width);
  });

  test(`detail quick assignment uses the conflict dialog and refreshed version at ${width}px`, async ({ page }) => {
    await page.setViewportSize({ width, height: 900 });
    const fixture = await ticketRoutes(page, 'ADMIN');
    let attempt = 0;
    let release = () => {};
    const gate = new Promise<void>(resolve => { release = resolve; });
    fixture.handle = async (route, url) => {
      if (!url.pathname.endsWith('/assignment')) return false;
      if (++attempt === 1) {
        await gate;
        await fail(route, 400, 'VALIDATION_FAILED', assignmentError);
        return true;
      }
      if (attempt !== 2) return false;
      fixture.tickets[0].version++;
      await fail(route, 409, 'TICKET_VERSION_CONFLICT');
      return true;
    };
    await openLedger(page);
    await row(page, '1').click();
    await expect(detail(page)).toContainText(longCategory);
    await expect(detail(page)).toContainText('Ưu tiên cao');
    await expect(routing(page)).toContainText(`Gợi ý: ${longAgent}`);
    await expect(routing(page).getByRole('button', { name: 'Phân công', exact: true })).toBeVisible();
    await capture(page, 'staff-detail-routing', width);
    const assign = routing(page).getByRole('button', { name: quickAssign, exact: true });
    await expect(assign).toHaveText('Gán ngay');
    await assign.click();
    await expect(assign).toBeDisabled();
    await expect(routing(page).getByRole('status')).toHaveText('Đang phân công…');
    await capture(page, 'staff-detail-assignment-loading', width);
    release();
    await expect(routing(page).getByRole('alert')).toHaveText(assignmentError);
    await capture(page, 'staff-detail-assignment-error', width);
    await assign.click();
    const dialog = page.getByRole('dialog', { name: 'Phiếu vừa được cập nhật' });
    await expect(dialog).toBeVisible();
    await capture(page, 'staff-detail-assignment-conflict', width);
    await dialog.getByRole('button', { name: 'Xem dữ liệu mới' }).click();
    await assign.click();
    await expect(detail(page)).toContainText('Đang xử lý');
    await expect(routing(page)).not.toContainText('Gợi ý:');
    expect(fixture.calls.filter(call => call.url.pathname.endsWith('/assignment')).map(call => JSON.parse(call.body!)))
      .toEqual([{ assignedAgentId: 'agent', version: 7 }, { assignedAgentId: 'agent', version: 7 },
        { assignedAgentId: 'agent', version: 8 }]);
    await capture(page, 'staff-detail-assigned', width);
  });
}

for (const width of [820, 1024, 1366, 1920]) {
  test(`selected ledger column keeps classification and leaves assignment to the detail at ${width}px`, async ({ page }) => {
    await page.setViewportSize({ width, height: 900 });
    await ticketRoutes(page, 'ADMIN');
    await openLedger(page);
    await expect(row(page, '1')).toContainText(longSubject);
    await expect(row(page, '1')).toContainText(`Gợi ý: ${longAgent}`);
    await expect(row(page, '1').locator('.tk-number')).not.toHaveCSS('border-right-style', 'dashed');
    await capture(page, 'staff-ledger-layout', width);
    await row(page, '1').click();
    const selected = page.locator('.tk-queue.with-detail');
    if (!(await selected.isVisible())) await page.getByRole('button', { name: 'Mở danh sách' }).click();
    await expect(selected.locator('.tk-row[aria-current=true] .tk-number')).toHaveCSS('border-right-style', 'dashed');
    await expect(selected.getByText(/Gợi ý:/)).toHaveCount(0);
    await expect(selected.getByText(longCategory)).toBeVisible();
    await expect(selected.getByText('Ưu tiên cao', { exact: true })).toBeVisible();
    await expect(selected.getByRole('button', { name: /^Gán ngay cho / })).toHaveCount(0);
    await expect(routing(page).getByRole('button', { name: quickAssign })).toBeVisible();
    expect(await selected.evaluate(element => element.scrollWidth <= element.clientWidth)).toBe(true);
    await capture(page, 'staff-ledger-selected', width);
    const search = selected.getByRole('searchbox');
    await search.fill('HD-0001');
    await selected.getByRole('button', { name: 'Thu gọn danh sách' }).click();
    const rail = page.getByRole('button', { name: 'Mở danh sách' });
    await expect(rail).toBeFocused();
    await rail.press('Enter');
    await expect(search).toHaveValue('HD-0001');
  });
}

test('an agent restoring the admin tab opens the default ticket queue', async ({ page }) => {
  await ticketRoutes(page, 'AGENT');
  await page.addInitScript(() => {
    history.replaceState({ app: { userId: 'agent', tab: 'ADMIN_USERS', profile: false, selection: null, portal: { screen: 'list' } } }, '');
  });
  await page.goto('/');
  await expect(page.locator('.tk-row').filter({ hasText: 'HD-0001' })).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Nhân viên' })).toHaveCount(0);
});

test('the agent badge counts only unfinished tickets assigned to the signed-in agent', async ({ page }) => {
  const fixture = await ticketRoutes(page, 'AGENT', [
    ticketFixture('1', { status: 'IN_PROGRESS', assignedAgentId: 'agent' }),
    ticketFixture('2', { status: 'WAITING_CUSTOMER', assignedAgentId: 'agent' }),
    ticketFixture('3', { status: 'RESOLVED', assignedAgentId: 'agent' }),
    ticketFixture('4', { status: 'CLOSED', assignedAgentId: 'agent' }),
    ticketFixture('5', { status: 'IN_PROGRESS', assignedAgentId: 'another-agent' }),
    ticketFixture('6'),
    ticketFixture('7', { status: 'IN_PROGRESS', assignedAgentId: 'agent' }),
  ]);
  fixture.handle = async (route, url) => {
    if (url.pathname !== '/api/v1/tickets' || url.searchParams.get('size') !== '1') return false;
    const status = url.searchParams.get('status');
    const mine = url.searchParams.get('assignedTo') === 'me';
    const matches = fixture.tickets.filter(ticket =>
      (!status || ticket.status === status) && (!mine || ticket.assignedAgentId === 'agent'));
    await route.fulfill({ json: { data: matches.slice(0, 1),
      page: { number: 0, size: 1, totalElements: matches.length, totalPages: matches.length } } });
    return true;
  };
  await page.goto('/');
  await expect(page.getByRole('button', { name: 'Phiếu của tôi' }).locator('.shell-count')).toHaveText('3');
});

test('agents see category and priority labels, with no recommendation or assignment', async ({ page }) => {
  await ticketRoutes(page, 'AGENT', [
    ticketFixture('1', { priority: 'LOW', recommendedAgentId: 'agent', recommendedAgentName: longAgent }),
    ticketFixture('2', { category: 'Kết nối' }),
    ticketFixture('3'),
    ticketFixture('4', { category: 'Tủ lạnh', priority: 'URGENT' }),
  ]);
  await page.goto('/');
  await expect(row(page, '4').locator('[data-priority=URGENT]')).toHaveText('Khẩn cấp');
  await expect(row(page, '1')).toContainText('Ưu tiên thấp');
  await expect(row(page, '2')).toContainText('Ưu tiên thường');
  await expect(row(page, '2')).toContainText('Kết nối');
  await expect(row(page, '3')).not.toContainText('Ưu tiên');
  await expect(row(page, '2').locator('.tk-classification')).toContainText('Phân loại');
  await expect(row(page, '2').locator('.tk-row-person')).not.toContainText('Kết nối');
  await expect(row(page, '3').getByText('Phân loại', { exact: true })).toHaveCount(0);
  await expect(page.getByText(/Gợi ý:/)).toHaveCount(0);
  await row(page, '1').click();
  await expect(detail(page)).toContainText('Ưu tiên thấp');
  await expect(page.getByRole('button', { name: /^Gán / })).toHaveCount(0);
});

test('a long conversation scrolls in its own pane and never the whole page', async ({ page }) => {
  await page.setViewportSize({ width: 1366, height: 600 });
  const fixture = await ticketRoutes(page, 'AGENT');
  fixture.handle = async (route, url) => {
    if (!url.pathname.endsWith('/messages')) return false;
    await payload(route, Array.from({ length: 12 }, (_, index) => ({ id: `m${index}`, authorId: 'customer', authorName: 'Khách hàng mẫu',
      authorRole: 'CUSTOMER', visibility: 'PUBLIC', body: `Tin số ${index + 1}`, createdAt: '2026-12-06T08:00:00Z' })));
    return true;
  };
  await page.goto('/');
  await row(page, '1').click();
  await expect(page.getByText('Tin số 12', { exact: true })).toBeVisible();
  expect(await page.locator('html').evaluate(element => element.scrollHeight - element.clientHeight)).toBe(0);
});

test('a status change keeps the ticket on screen and stamps it once', async ({ page }) => {
  await page.setViewportSize({ width: 1366, height: 900 });
  const fixture = await ticketRoutes(page, 'ADMIN', [ticketFixture('1', { status: 'IN_PROGRESS', assignedAgentId: 'agent' })]);
  let release = () => {};
  const gate = new Promise<void>(resolve => { release = resolve; });
  let resolved = false;
  fixture.handle = async (route, url) => {
    if (url.pathname.endsWith('/transitions')) {
      Object.assign(fixture.tickets[0], { status: 'RESOLVED', version: 8 });
      resolved = true;
      await payload(route, fixture.tickets[0]);
      return true;
    }
    if (resolved && route.request().method() === 'GET') await gate;
    return false;
  };
  await openLedger(page);
  await row(page, '1').click();
  const stamp = detail(page).locator('.tk-stamp');
  await expect(stamp).toHaveText('Đang xử lý');
  await expect(stamp).not.toHaveClass(/tk-stamped/);
  await page.getByRole('button', { name: 'Đánh dấu đã giải quyết' }).click();
  await expect.poll(() => resolved).toBe(true);
  await expect(page.locator('.tk-register')).toHaveAttribute('aria-busy', 'true');
  await expect(row(page, '1')).toBeVisible();
  await expect(stamp).toHaveText('Đang xử lý');
  release();
  await expect(stamp).toHaveText('Đã giải quyết');
  await expect(stamp).toHaveClass(/tk-stamped/);
  await expect(row(page, '1')).toContainText('Đã giải quyết');
  await page.reload();
  await expect(stamp).toHaveText('Đã giải quyết');
  await expect(stamp).not.toHaveClass(/tk-stamped/);
});

test('staff transition dialogs send the public question and allow an admin to close a resolved ticket', async ({ page }) => {
  const fixture = await ticketRoutes(page, 'ADMIN', [
    ticketFixture('1', { status: 'IN_PROGRESS', assignedAgentId: 'agent' }), ticketFixture('2', { status: 'RESOLVED' }),
  ]);
  fixture.handle = async (route, url) => {
    if (!url.pathname.endsWith('/transitions')) return false;
    const request = route.request().postDataJSON();
    const ticket = fixture.tickets.find(t => url.pathname.endsWith('/' + t.id + '/transitions'))!;
    ticket.version++;
    ticket.status = request.action === 'REQUEST_INFO' ? 'WAITING_CUSTOMER' : 'CLOSED';
    await payload(route, ticket);
    return true;
  };
  await openLedger(page);
  await row(page, '1').click();
  await page.getByRole('button', { name: 'Yêu cầu thêm thông tin' }).click();
  const dialog = page.getByRole('dialog', { name: 'Yêu cầu thêm thông tin', exact: true });
  await expect(dialog.getByRole('button', { name: 'Gửi câu hỏi' })).toBeDisabled();
  await dialog.getByLabel('Câu hỏi gửi cho khách hàng').fill('  TV đang dùng cổng nào?  ');
  await dialog.getByRole('button', { name: 'Gửi câu hỏi' }).click();
  await expect(dialog).toHaveCount(0);
  await page.getByRole('button', { name: 'Về danh sách' }).click();
  await row(page, '2').click();
  await page.getByRole('button', { name: 'Xác nhận đóng' }).click();
  await page.getByRole('button', { name: 'Đồng ý đóng' }).click();
  await expect.poll(() => fixture.calls.filter(c => c.url.pathname.endsWith('/transitions'))
    .map(c => JSON.parse(c.body!))).toEqual([
    { action: 'REQUEST_INFO', version: 7, question: 'TV đang dùng cổng nào?' },
    { action: 'CLOSE', version: 7 },
  ]);
});
