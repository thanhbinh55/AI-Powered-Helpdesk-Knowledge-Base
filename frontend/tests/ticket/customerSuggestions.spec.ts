import { expect, test } from '@playwright/test';
import { capture, fail, payload, ticketFixture, ticketRoutes } from './fixture';

for (const width of [390, 1366]) {
  test(`customer suggestions debounce and support feedback and ticket creation at ${width}px`, async ({ page }) => {
    await page.setViewportSize({ width, height: 900 });
    await page.clock.install();
    const fixture = await ticketRoutes(page, 'CUSTOMER');
    let feedbackAttempts = 0;
    let release = () => {};
    const feedbackGate = new Promise<void>(resolve => { release = resolve; });
    fixture.handle = async (route, url) => {
      if (url.pathname.endsWith('/public-search')) {
        if (url.searchParams.get('q') === 'TV mất nguồn') await fail(route, 500, 'INTERNAL_SERVER_ERROR');
        else await payload(route, [
          { documentId: 'hdmi', title: 'Khắc phục lỗi âm thanh HDMI', excerpt: '# Kiểm tra **dây cáp** trước khi khởi động lại.',
            category: 'Âm thanh và hình ảnh' },
          { documentId: 'settings', title: 'Cài đặt đầu ra âm thanh', excerpt: 'Chọn đúng thiết bị trong phần cài đặt.' },
          { documentId: 'warranty', title: 'Kiểm tra bảo hành', excerpt: 'Chuẩn bị số sê-ri thiết bị.' },
          { documentId: 'extra', title: 'Bài viết thứ tư', excerpt: 'Nằm ngoài giới hạn hiển thị.' },
        ]);
        return true;
      }
      if (url.pathname.endsWith('/hdmi/feedback')) {
        if (++feedbackAttempts === 1) await fail(route, 404, 'RESOURCE_NOT_FOUND');
        else {
          await feedbackGate;
          await route.fulfill({ status: 204 });
        }
        return true;
      }
      if (url.pathname.endsWith('/documents/hdmi')) {
        await fail(route, 500, 'INTERNAL_SERVER_ERROR');
        return true;
      }
      return false;
    };
    const searchCalls = () => fixture.calls.filter(call => call.url.pathname.endsWith('/public-search'));
    await page.goto('/');
    const row = page.locator('.tk-row').filter({ hasText: 'HD-0001' });
    await expect(row).toBeVisible();
    await expect(row).not.toContainText(/Ưu tiên|Gợi ý:/);
    await row.click();
    await expect(page.locator('.tk-slip')).toBeVisible();
    await expect(page.getByText('Ưu tiên cao', { exact: true })).toHaveCount(0);
    await expect(page.getByText(/Gợi ý:/)).toHaveCount(0);
    await expect(page.getByRole('button', { name: /^Gán / })).toHaveCount(0);
    await capture(page, 'customer-classification-hidden', width);
    await page.getByRole('button', { name: 'Về danh sách' }).click();
    await page.getByRole('button', { name: 'Tạo yêu cầu mới' }).click();

    const subject = page.getByLabel('Tiêu đề', { exact: true });
    await subject.fill('  TV  ');
    await page.clock.runFor(600);
    expect(searchCalls()).toHaveLength(0);
    for (const value of ['TV mất', 'TV mất tiếng', ' TV mất tiếng HDMI ']) {
      await subject.fill(value);
      await page.clock.runFor(100);
    }
    expect(searchCalls()).toHaveLength(0);
    await page.clock.runFor(500);
    await expect(page.getByRole('heading', { name: 'Có thể bạn cần' })).toBeVisible();
    expect(searchCalls().map(call => [...call.url.searchParams])).toEqual([[['q', 'TV mất tiếng HDMI'], ['limit', '3']]]);
    await expect(page.getByRole('status')).toContainText('Có 3 bài viết');
    await expect(page.getByRole('button', { name: 'Bài viết thứ tư' })).toHaveCount(0);
    expect(await subject.evaluate(input => document.activeElement === input)).toBe(true);
    await capture(page, 'customer-article-suggestions', width);

    const article = page.getByRole('button', { name: 'Khắc phục lỗi âm thanh HDMI' });
    await expect(article).toHaveAttribute('aria-expanded', 'false');
    const chevron = article.locator('.lucide-chevron-down');
    await expect(chevron).toBeVisible();
    const read = page.waitForResponse(response => new URL(response.url()).pathname.endsWith('/documents/hdmi'));
    await article.click();
    expect((await read).status()).toBe(500);
    await expect(article).toHaveAttribute('aria-expanded', 'true');
    await expect(chevron).toHaveCSS('rotate', '180deg');
    await expect(page.getByText('Kiểm tra dây cáp trước khi khởi động lại.')).toBeVisible();
    await expect(page.getByText('Âm thanh và hình ảnh')).toBeVisible();
    await expect(page.getByRole('alert')).toHaveCount(0);
    await capture(page, 'customer-article-expanded', width);
    const helpful = page.getByRole('button', { name: 'Hữu ích', exact: true });
    await helpful.click();
    await expect(page.getByRole('alert')).toContainText('Chưa gửi được đánh giá.');
    await capture(page, 'customer-article-feedback-error', width);
    await helpful.click();
    await expect(page.getByText('Đang gửi đánh giá…')).toBeVisible();
    await capture(page, 'customer-article-feedback-loading', width);
    release();
    await expect(helpful).toHaveAttribute('aria-pressed', 'true');
    await expect(page.getByRole('status').filter({ hasText: 'Cảm ơn' })).toBeVisible();
    expect(fixture.calls.filter(call => call.url.pathname.endsWith('/hdmi/feedback')).map(call => JSON.parse(call.body!)))
      .toEqual([{ helpful: true }, { helpful: true }]);
    await capture(page, 'customer-article-feedback-sent', width);

    const failure = page.waitForResponse(response => new URL(response.url()).searchParams.get('q') === 'TV mất nguồn');
    await subject.fill('TV mất nguồn');
    await page.clock.runFor(550);
    expect((await failure).status()).toBe(500);
    await expect(page.getByRole('heading', { name: 'Có thể bạn cần' })).toHaveCount(0);
    await page.getByLabel('Mô tả vấn đề').fill('Thiết bị không lên nguồn dù đã kiểm tra dây điện.');
    await capture(page, 'customer-article-search-unavailable', width);
    await page.getByRole('button', { name: 'Gửi yêu cầu' }).click();
    await expect(page.getByRole('heading', { name: 'TV mất nguồn' })).toBeVisible();
    const creation = fixture.calls.filter(call => call.method === 'POST' && call.url.pathname === '/api/v1/tickets');
    expect(creation.map(call => JSON.parse(call.body!))).toEqual([
      { subject: 'TV mất nguồn', description: 'Thiết bị không lên nguồn dù đã kiểm tra dây điện.' },
    ]);
  });
}

test('customer suggestions remove a revoked article and reload the results', async ({ page }) => {
  const fixture = await ticketRoutes(page, 'CUSTOMER', []);
  let searches = 0;
  fixture.handle = async (route, url) => {
    if (url.pathname.endsWith('/public-search')) {
      searches++;
      await payload(route, [
        { documentId: 'revoked', title: 'Bài viết đã thu hồi', excerpt: 'Đoạn trích cũ.' },
        { documentId: 'available', title: 'Bài viết còn khả dụng', excerpt: 'Đoạn trích mới.' },
      ]);
    } else if (url.pathname.endsWith('/documents/revoked')) await fail(route, 403, 'FORBIDDEN');
    else return false;
    return true;
  };
  await page.goto('/');
  await page.getByRole('button', { name: 'Tạo yêu cầu mới' }).click();
  await page.getByLabel('Tiêu đề', { exact: true }).fill('Lỗi âm thanh');
  const revoked = page.getByRole('button', { name: 'Bài viết đã thu hồi' });
  await revoked.click();
  await expect(page.getByRole('alert')).toHaveText('Bài viết không còn khả dụng');
  await expect.poll(() => searches).toBe(2);
  await expect(page.getByRole('button', { name: 'Bài viết còn khả dụng' })).toBeVisible();
  await expect(revoked).toHaveCount(0);
  await expect(page.getByText('Đoạn trích cũ.')).toHaveCount(0);
  await expect(page.getByRole('button', { name: 'Hữu ích', exact: true })).toHaveCount(0);
});

test('customer suggestions abort an older search and ignore its result', async ({ page }) => {
  const fixture = await ticketRoutes(page, 'CUSTOMER', []);
  let release = () => {};
  const gate = new Promise<void>(resolve => { release = resolve; });
  fixture.handle = async (route, url) => {
    if (!url.pathname.endsWith('/public-search')) return false;
    const older = url.searchParams.get('q') === 'Lỗi âm thanh';
    if (older) await gate;
    await payload(route, [{
      documentId: older ? 'old' : 'new', title: older ? 'Bài viết cũ' : 'Bài viết đúng chủ đề', excerpt: 'Nội dung.',
    }]).catch(() => undefined);
    return true;
  };
  await page.goto('/');
  await page.getByRole('button', { name: 'Tạo yêu cầu mới' }).click();
  const subject = page.getByLabel('Tiêu đề', { exact: true });
  await subject.fill('Lỗi âm thanh');
  await expect.poll(() => fixture.calls.some(call => call.url.searchParams.get('q') === 'Lỗi âm thanh')).toBe(true);
  const aborted = page.waitForEvent('requestfailed', { predicate: request => new URL(request.url()).searchParams.get('q') === 'Lỗi âm thanh' });
  await subject.fill('Lỗi màn hình');
  await aborted;
  release();
  await expect(page.getByRole('button', { name: 'Bài viết đúng chủ đề' })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Bài viết cũ' })).toHaveCount(0);
});

for (const width of [390, 820, 1366, 1920]) {
  test(`prefilled form retains typing while full articles load and scroll at ${width}px`, async ({ page }) => {
    await page.setViewportSize({ width, height: 900 });
    const fixture = await ticketRoutes(page, 'CUSTOMER', []);
    const subject = 'TV mất âm thanh HDMI';
    const typedDescription = 'Tôi đã thử hai cổng HDMI nhưng TV vẫn chưa có tiếng.';
    const fullTitle = 'Cách kiểm tra kết nối HDMI';
    const excerpt = 'Kiểm tra dây cáp và đầu ra âm thanh.';
    const missing = 'Hướng dẫn cài đặt đầu ra âm thanh';
    let release = () => {};
    const gate = new Promise<void>(resolve => { release = resolve; });
    fixture.handle = async (route, url) => {
      if (url.pathname.endsWith('/public-search')) await payload(route, [
        { documentId: 'hdmi', title: fullTitle, excerpt },
        { documentId: 'settings', title: missing, excerpt: 'Mở phần cài đặt âm thanh.' },
      ]);
      else if (url.pathname.endsWith('/documents/hdmi')) {
        await gate;
        await payload(route, {
          content: '## Kiểm tra cổng kết nối\n\nChọn **đầu ra HDMI** trong phần cài đặt.\n\n'
            + Array.from({ length: 24 }, (_, index) => `- Bước ${index + 1}. Kiểm tra kết nối giữa TV và thiết bị nguồn.`).join('\n'),
          myVote: true,
        });
      } else if (url.pathname.endsWith('/documents/settings')) await payload(route, { content: null });
      else return false;
      return true;
    };
    await page.goto('/');
    await page.getByRole('button', { name: 'Hỏi đáp', exact: true }).click();
    // The base Hỏi đáp screen is a stub. Use the history entry that its onCreateTicket callback writes.
    await page.evaluate(value => {
      history.pushState({ app: { ...history.state.app, tab: 'QUEUE', portal: { screen: 'create', subject: value } } }, '');
      dispatchEvent(new PopStateEvent('popstate', { state: history.state }));
    }, subject);

    const title = page.getByLabel('Tiêu đề', { exact: true });
    const description = page.getByLabel('Mô tả vấn đề');
    await expect(title).toHaveValue(subject);
    await expect(description).toBeFocused();
    await description.pressSequentially(typedDescription);
    const toggle = page.getByRole('button', { name: fullTitle, exact: true });
    await expect(toggle).toBeVisible();
    await expect(description).toBeFocused();
    await capture(page, 'customer-ticket-prefilled', width);

    await toggle.click();
    await expect(page.getByText(excerpt)).toBeVisible();
    await expect(page.getByRole('status').filter({ hasText: 'Đang tải bài viết…' })).toBeAttached();
    await capture(page, 'customer-full-article-loading', width);
    await toggle.click();
    await toggle.click();
    release();
    const article = page.getByRole('region', { name: fullTitle });
    await expect(article.getByRole('heading', { name: 'Kiểm tra cổng kết nối' })).toBeVisible();
    await expect(article.locator('strong')).toHaveText('đầu ra HDMI');
    await expect(page.getByRole('button', { name: 'Hữu ích' })).toHaveAttribute('aria-pressed', 'true');
    await toggle.focus();
    await page.keyboard.press('Tab');
    await expect(article).toBeFocused();
    await capture(page, 'customer-full-article', width);
    await page.keyboard.press('End');
    await expect.poll(() => article.evaluate(element => element.scrollTop)).toBeGreaterThan(0);
    await toggle.click();
    await toggle.click();
    const detailCalls = () => fixture.calls.filter(call => call.url.pathname.endsWith('/documents/hdmi'));
    await expect(article).toBeVisible();
    expect(detailCalls().map(call => [...call.url.searchParams])).toEqual([[['chunkPage', '0'], ['chunkSize', '1']]]);
    await toggle.click();

    const empty = page.waitForResponse(response => new URL(response.url()).pathname.endsWith('/documents/settings'));
    await page.getByRole('button', { name: missing }).click();
    await empty;
    await expect(page.getByText('Mở phần cài đặt âm thanh.')).toBeVisible();
    await expect(page.getByRole('region', { name: missing })).toHaveCount(0);
    await expect(page.getByRole('alert')).toHaveCount(0);
    await capture(page, 'customer-full-article-no-content', width);
    await expect(description).toHaveValue(typedDescription);
    await title.fill(subject + ' tại nhà');
    await expect(toggle).toBeVisible();
    await toggle.click();
    await expect(article).toBeVisible();
    expect(detailCalls()).toHaveLength(1);
    await title.fill(subject);
    await page.getByRole('button', { name: 'Gửi yêu cầu' }).click();
    await expect(page.getByRole('heading', { name: subject, exact: true })).toBeVisible();
    const creation = fixture.calls.find(call => call.method === 'POST' && call.url.pathname === '/api/v1/tickets');
    expect(JSON.parse(creation!.body!)).toEqual({ subject, description: typedDescription });
  });
}

test('customer pages scroll as one, start at the top and stay still when the content fits', async ({ page }) => {
  await page.setViewportSize({ width: 1366, height: 650 });
  const fixture = await ticketRoutes(page, 'CUSTOMER', [ticketFixture('1')]);
  await page.goto('/');
  const shell = page.locator('.shell');
  const row = page.locator('.tk-row').filter({ hasText: 'HD-0001' });
  await expect(row).toBeVisible();
  expect(await shell.evaluate(element => element.scrollHeight - element.clientHeight)).toBe(0);
  expect(await page.locator('.tk-hero').evaluate(hero => hero.getBoundingClientRect().bottom)).toBeLessThan(140);

  fixture.tickets = Array.from({ length: 12 }, (_, index) => ticketFixture(`${index + 1}`));
  await page.reload();
  const last = page.locator('.tk-row').last();
  await last.scrollIntoViewIfNeeded();
  expect(await shell.evaluate(element => element.scrollTop)).toBeGreaterThan(0);
  const left = (selector: string) => page.locator(selector).evaluate(element => element.getBoundingClientRect().left);
  expect(await left('.tk-hero h1')).toBeCloseTo(await left('.shell-brand'), 0);
  await expect(page.getByRole('navigation', { name: 'Cổng khách hàng' })).toBeInViewport();
  await last.click();
  await expect(page.locator('.tk-slip')).toBeVisible();
  expect(await shell.evaluate(element => element.scrollTop)).toBe(0);
});

test('hovering the customer bar never moves its items', async ({ page }) => {
  await page.setViewportSize({ width: 1366, height: 900 });
  await ticketRoutes(page, 'CUSTOMER');
  await page.goto('/');
  const items = page.locator('.shell-customer-bar button');
  await expect(items).toHaveCount(4);
  const edges = () => items.evaluateAll(buttons => buttons.map(button => {
    const { left, right } = button.getBoundingClientRect();
    return [left, right];
  }));
  await page.evaluate(() => document.fonts.ready);
  const before = await edges();
  for (const item of await items.all()) {
    await item.hover();
    expect(await edges()).toEqual(before);
  }
  await items.nth(1).click();
  expect(await edges()).toEqual(before);
});

for (const viewport of [{ width: 1366, height: 768 }, { width: 390, height: 844 }]) {
  test(`customer can see 380px of a long conversation and reply at ${viewport.width}px`, async ({ page }) => {
    await page.setViewportSize(viewport);
    const ticket = ticketFixture('1', { status: 'IN_PROGRESS', subject: 'Kiểm tra cáp HDMI của TV', assignedAgentName: 'Trần Văn An' });
    const fixture = await ticketRoutes(page, 'CUSTOMER', [ticket]);
    fixture.handle = async (route, url) => {
      if (url.pathname.endsWith('/status-changes')) {
        await payload(route, []);
        return true;
      }
      if (!url.pathname.endsWith('/messages')) return false;
      await payload(route, Array.from({ length: 12 }, (_, index) => ({
        id: `m${index}`, authorId: 'customer', authorName: 'Khách hàng mẫu', authorRole: 'CUSTOMER',
        visibility: 'PUBLIC', body: `Tin nhắn về cáp HDMI số ${index + 1}`, createdAt: ticket.createdAt,
      })));
      return true;
    };
    await page.goto('/');
    await page.locator('.tk-row').filter({ hasText: ticket.ticketNumber }).click();
    const thread = page.getByRole('list', { name: 'Hội thoại' });
    await expect(thread.getByRole('listitem')).toHaveCount(13);
    const { y, height } = (await thread.boundingBox())!;
    expect(height).toBeGreaterThanOrEqual(380);
    expect(y + height).toBeLessThan(viewport.height);
    await expect(page.getByRole('button', { name: 'Gửi phản hồi' })).toBeInViewport({ ratio: 1 });
  });
}
