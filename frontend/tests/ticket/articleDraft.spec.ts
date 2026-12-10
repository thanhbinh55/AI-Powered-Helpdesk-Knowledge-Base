import { expect, test } from '@playwright/test';
import { buildArticleDraft } from '../../src/features/ticket/articleDraft';
import { capture, fail, openLedger, payload, ticketFixture, ticketRoutes } from './fixture';

const subject = 'Khắc phục lỗi âm thanh HDMI';
const composeLabel = 'Soạn bài từ phiếu này';
const summary = {
  summary: 'TV mất tiếng khi chuyển sang HDMI.',
  keyPoints: ['Kiểm tra dây cáp.\nThử cổng HDMI khác.', 'Chọn lại đầu ra âm thanh.'],
  nextAction: 'Gọi lại cho khách.',
};

test('draft keeps its three headings and omits names, contacts and staff instructions', () => {
  const ticket = ticketFixture('1', { subject: `${subject} KHÁCH HÀNG MẪU hd-0001 0912 345 678 an+hd@example.test`, assignedAgentName: 'Trần Văn An' });
  const message = {
    id: 'msg', ticketId: '1', authorId: 'staff', authorName: 'Nguyễn Hà',
    authorRole: 'AGENT' as const, body: 'TV', visibility: 'INTERNAL' as const, createdAt: ticket.createdAt,
  };
  expect(buildArticleDraft(ticket, [message, { ...message, authorName: 'An' }], {
    summary: 'TV (55 inch) lỗi HDMI.\nKhách hàng mẫu trần văn an NGUYỄN HÀ HD-0001 an+hd@example.test +84 (0) 912-345-678 0912 345 678',
    keyPoints: [...summary.keyPoints, 'CMND: 123456789, CCCD: 123456789012, thẻ: 1234567890123 và 4200 0000 0000 0000.'],
    nextAction: summary.nextAction,
  })).toEqual({
    title: subject,
    content: '## Vấn đề\n\nTV (55 inch) lỗi HDMI.\n\n## Cách xử lý\n\n- Kiểm tra dây cáp. Thử cổng HDMI khác.\n- Chọn lại đầu ra âm thanh.\n- CMND: , CCCD: , thẻ: và .\n\n## Khi nào cần tạo yêu cầu hỗ trợ',
  });
  expect(buildArticleDraft(ticket, [])).toEqual({
    title: subject, content: `## Vấn đề\n\n${subject}\n\n## Cách xử lý\n\n## Khi nào cần tạo yêu cầu hỗ trợ`,
  });
});

test('draft preview strips links, images and HTML from ticket text', async ({ page }) => {
  const unsafeSubject = '[Trợ giúp](/help)';
  const unsafeSummary = '![Ảnh](https://example.test/image.png) và <em>ghi chú</em>';
  const unsafePoint = '[Kiểm tra](/guide) tại www.example.test';
  const fixture = await ticketRoutes(page, 'ADMIN', [ticketFixture('1', { subject: unsafeSubject, status: 'RESOLVED' })]);
  fixture.handle = async (route, url) => {
    if (!url.pathname.endsWith('/ai-summary')) return false;
    await payload(route, { summary: unsafeSummary, keyPoints: [unsafePoint] });
    return true;
  };
  await openLedger(page);
  await page.locator('.tk-row').filter({ hasText: 'HD-0001' }).click();
  await page.getByRole('button', { name: composeLabel }).click();
  const preview = page.getByRole('region', { name: 'Xem trước' });
  await expect(preview).toContainText('Ảnh và ghi chú');
  await expect(preview).toContainText('Kiểm tra tại');
  await expect(preview.locator('a, img, em')).toHaveCount(0);
  await expect(page.getByLabel('Tiêu đề', { exact: true })).toHaveValue('Trợ giúp');
  expect(buildArticleDraft(fixture.tickets[0], []).content).toContain('## Vấn đề\n\nTrợ giúp');
});

for (const width of [390, 820, 1366, 1920]) {
  test(`admin drafts a resolved ticket and confirms before going back at ${width}px`, async ({ page }) => {
    await page.setViewportSize({ width, height: 900 });
    const fixture = await ticketRoutes(page, 'ADMIN', [ticketFixture('1', { subject, status: 'RESOLVED' })]);
    let release = () => {};
    const gate = new Promise<void>(resolve => { release = resolve; });
    fixture.handle = async (route, url) => {
      if (!url.pathname.endsWith('/ai-summary')) return false;
      await gate;
      await payload(route, summary);
      return true;
    };
    await openLedger(page);
    await page.locator('.tk-row').filter({ hasText: 'HD-0001' }).click();
    const compose = page.getByRole('button', { name: composeLabel, exact: true });
    await expect(compose).toHaveAccessibleDescription('Bài viết dành cho mọi khách hàng. Không đưa dữ liệu cá nhân vào bài.');
    if (width === 390) expect((await compose.boundingBox())!.height).toBeGreaterThanOrEqual(44);
    await capture(page, 'ticket-article-ready', width);
    await compose.evaluate(button => {
      (button as HTMLButtonElement).click();
      (button as HTMLButtonElement).click();
    });
    await expect(page.getByRole('button', { name: 'Đang tạo bản nháp…' })).toBeDisabled();
    await capture(page, 'ticket-article-loading', width);
    release();
    await expect(page.getByRole('heading', { name: 'Soạn bài mới' })).toBeVisible();
    await expect(page.getByLabel('Tiêu đề', { exact: true })).toHaveValue(subject);
    const content = page.getByLabel('Nội dung Markdown');
    await expect(content).toHaveValue(buildArticleDraft(fixture.tickets[0], [], summary).content);
    await expect(page.getByText(/Bản nháp lấy từ phiếu/)).toBeVisible();
    expect(fixture.calls.filter(call => call.url.pathname.endsWith('/ai-summary'))).toHaveLength(1);
    await capture(page, 'ticket-article-draft', width);
    await content.fill('Bản nháp đang chỉnh sửa');
    await page.getByRole('button', { name: 'Quay lại', exact: true }).click();
    const discard = page.getByRole('dialog', { name: 'Bỏ thay đổi?' });
    await expect(discard).toBeVisible();
    await capture(page, 'ticket-article-discard', width);
    await discard.getByRole('button', { name: 'Tiếp tục soạn' }).click();
    await expect(content).toHaveValue('Bản nháp đang chỉnh sửa');
    await page.getByRole('button', { name: 'Quay lại', exact: true }).click();
    await discard.getByRole('button', { name: 'Bỏ thay đổi' }).click();
    await expect(page.locator('.tk-slip')).toContainText('HD-0001');
    await expect(compose).toBeVisible();
    expect(fixture.calls.every(call => !call.url.pathname.endsWith('/knowledge/articles'))).toBe(true);
  });
}

for (const { role, status } of [
  { role: 'ADMIN', status: 'OPEN' }, { role: 'AGENT', status: 'RESOLVED' }, { role: 'CUSTOMER', status: 'RESOLVED' },
] as const) {
  test(`${role} cannot draft from a ${status} ticket`, async ({ page }) => {
    await ticketRoutes(page, role, [ticketFixture('1', { status, assignedAgentId: 'agent' })]);
    if (role === 'ADMIN') await openLedger(page);
    else {
      await page.goto('/');
      if (role === 'AGENT') await page.getByRole('button', { name: 'Phiếu của tôi' }).click();
    }
    await page.locator('.tk-row').filter({ hasText: 'HD-0001' }).click();
    await expect(page.locator('.tk-slip')).toBeVisible();
    await expect(page.getByRole('button', { name: composeLabel })).toHaveCount(0);
  });
}

for (const width of [390, 1366]) {
  test(`admin can draft a closed ticket when the summary API is unavailable at ${width}px`, async ({ page }) => {
    await page.setViewportSize({ width, height: 900 });
    const fixture = await ticketRoutes(page, 'ADMIN', [ticketFixture('1', { subject, status: 'CLOSED' })]);
    fixture.handle = async (route, url) => {
      if (!url.pathname.endsWith('/ai-summary')) return false;
      await fail(route, 500, 'INTERNAL_SERVER_ERROR');
      return true;
    };
    await openLedger(page);
    await page.locator('.tk-row').filter({ hasText: 'HD-0001' }).click();
    await page.getByRole('button', { name: composeLabel }).click();
    await expect(page.getByLabel('Nội dung Markdown')).toHaveValue(buildArticleDraft(fixture.tickets[0], []).content);
    await expect(page.getByRole('alert')).toHaveCount(0);
    await capture(page, 'ticket-article-without-summary', width);
  });
}

test('admin reuses a summary generated before resolving the ticket', async ({ page }) => {
  await page.setViewportSize({ width: 1366, height: 900 });
  const fixture = await ticketRoutes(page, 'ADMIN', [ticketFixture('1', { subject, status: 'IN_PROGRESS' })]);
  fixture.handle = async (route, url) => {
    if (url.pathname.endsWith('/ai-summary')) await payload(route, summary);
    else if (url.pathname.endsWith('/transitions')) {
      fixture.tickets[0].status = 'RESOLVED';
      await payload(route, fixture.tickets[0]);
    } else return false;
    return true;
  };
  await openLedger(page);
  await page.locator('.tk-row').filter({ hasText: 'HD-0001' }).click();
  await page.getByRole('button', { name: 'Trợ lý AI', exact: true }).click();
  await page.getByRole('button', { name: 'Tạo tóm tắt', exact: true }).click();
  await expect(page.getByRole('region', { name: 'Nội dung tóm tắt' })).toContainText(summary.summary);
  await page.getByRole('button', { name: 'Đóng trợ lý AI' }).click();
  await page.getByRole('button', { name: 'Đánh dấu đã giải quyết' }).click();
  await page.getByRole('button', { name: composeLabel }).click();
  await expect(page.getByLabel('Nội dung Markdown')).toHaveValue(buildArticleDraft(fixture.tickets[0], [], summary).content);
  expect(fixture.calls.filter(call => call.url.pathname.endsWith('/ai-summary'))).toHaveLength(1);
});

for (const destination of ['another ticket', 'another tab']) {
  test(`late draft stays off screen after moving to ${destination}`, async ({ page }) => {
    const fixture = await ticketRoutes(page, 'ADMIN', [ticketFixture('1', { subject, status: 'RESOLVED' }), ticketFixture('2')]);
    let release = () => {};
    const gate = new Promise<void>(resolve => { release = resolve; });
    fixture.handle = async (route, url) => {
      if (!url.pathname.endsWith('/ai-summary')) return false;
      await gate;
      await payload(route, summary);
      return true;
    };
    await openLedger(page);
    await page.locator('.tk-row').filter({ hasText: 'HD-0001' }).click();
    await page.getByRole('button', { name: composeLabel }).click();
    await expect.poll(() => fixture.calls.filter(call => call.url.pathname.endsWith('/ai-summary')).length).toBe(1);
    if (destination === 'another ticket') {
      await page.locator('.tk-row').filter({ hasText: 'HD-0002' }).click();
      await expect(page.locator('.tk-slip')).toContainText('HD-0002');
    } else {
      await page.getByRole('button', { name: 'Hỏi đáp', exact: true }).click();
      await expect(page.getByRole('heading', { name: 'Hỏi đáp', exact: true })).toBeVisible();
    }
    const response = page.waitForResponse(res => res.url().endsWith('/ai-summary'));
    release();
    await response;
    // Allow the response handlers and any resulting navigation to run.
    await page.evaluate(() => new Promise(resolve => requestAnimationFrame(() => requestAnimationFrame(resolve))));
    await expect(page.getByRole('heading', { name: 'Soạn bài mới' })).toHaveCount(0);
  });
}
