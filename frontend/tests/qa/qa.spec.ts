import { expect, test, type Page, type Route } from '@playwright/test';
import type { PublicArticleDto, UserRole } from '../../src/types/api';
import { documentFixture } from '../knowledge/fixture';
import { capture, fail, payload, ticketRoutes } from '../ticket/fixture';

const cursorPayload = (
  route: Route,
  data: PublicArticleDto[],
  hasNext = false,
  nextCursor: string | null = null,
  totalElements = data.length,
) => route.fulfill({ json: { data, page: { size: 10, hasNext, nextCursor, totalElements } } });

const article: PublicArticleDto = {
  documentId: 'hdmi', title: 'Khắc phục lỗi âm thanh HDMI',
  excerpt: '# Kiểm tra **dây cáp** và chọn đúng cổng HDMI trước khi khởi động lại thiết bị.',
  category: 'TV', tags: ['HDMI', 'Âm thanh'], helpfulCount: 12, notHelpfulCount: 2,
  viewCount: 38, updatedAt: '2026-12-06T08:00:00Z',
};
const warranty: PublicArticleDto = {
  documentId: 'warranty', title: 'Tra cứu bảo hành cho sản phẩm đã mua',
  excerpt: 'Chuẩn bị số sê-ri và hóa đơn để kiểm tra thời hạn bảo hành của sản phẩm.',
  category: 'Bảo hành', tags: ['Hóa đơn'],
};
const returns: PublicArticleDto = {
  documentId: 'returns', title: 'Đổi trả sản phẩm mua trực tuyến',
  excerpt: 'Kiểm tra điều kiện đổi trả và chuẩn bị thông tin đơn hàng trước khi liên hệ.',
};
const detail = documentFixture(article.documentId, {
  ...article, published: true, viewCount: 39, myVote: true,
  content: '## Kiểm tra kết nối\n\nNếu TV không có tiếng khi dùng HDMI, hãy kiểm tra kết nối theo các bước sau.\n\n'
    + '1. Kiểm tra **dây cáp HDMI** đã cắm chặt ở cả hai đầu.\n'
    + '2. Chọn đúng cổng HDMI trong mục Nguồn của TV.\n'
    + '3. Khởi động lại TV và thiết bị phát.\n\n'
    + '> Nếu vẫn chưa nghe được âm thanh, thử dùng một cổng HDMI khác trên TV.',
});
const openQa = async (page: Page) => {
  await page.goto('/');
  const menu = page.getByRole('button', { name: 'Mở menu' });
  await expect(page.locator('.shell')).toBeVisible();
  if (await menu.isVisible()) await menu.click();
  await page.getByRole('button', { name: 'Hỏi đáp', exact: true }).click();
};

const search = async (page: Page, query: string) => {
  await page.getByRole('searchbox', { name: 'Tìm bài viết' }).fill(query);
  await page.getByRole('button', { name: 'Tìm kiếm' }).click();
};

const assertLayout = async (page: Page) => {
  expect(await page.locator('.qa').evaluate(element => element.scrollWidth <= element.clientWidth)).toBe(true);
  const bar = page.locator('.shell-customer-bar');
  if (await bar.isVisible()) {
    expect(await bar.evaluate(element => {
      const bounds = element.getBoundingClientRect();
      const items = [...element.querySelectorAll('button')].map(button => button.getBoundingClientRect());
      return items.every((item, index) => item.left >= bounds.left && item.right <= bounds.right &&
        item.width >= 44 && item.height >= 44 && (!index || item.left >= items[index - 1].right));
    })).toBe(true);
  }
};

test('a selected vote can be removed to return the score to zero', async ({ page }) => {
  const fixture = await ticketRoutes(page, 'CUSTOMER', []);
  let myVote: boolean | null = null;
  fixture.handle = async (route, url) => {
    if (url.pathname.endsWith('/public-search/cursor')) {
      await cursorPayload(route, [article]);
    } else if (url.pathname.endsWith('/documents/hdmi')) {
      await payload(route, { ...detail, helpfulCount: 0, notHelpfulCount: 0, myVote });
    } else if (url.pathname.endsWith('/feedback')) {
      myVote = route.request().method() === 'DELETE' ? null : route.request().postDataJSON().helpful;
      await payload(route, { helpfulCount: myVote === true ? 1 : 0, notHelpfulCount: myVote === false ? 1 : 0, myVote });
    } else return false;
    return true;
  };
  await openQa(page);
  await expect(page.getByRole('img', { name: 'Clarune' })).toBeVisible();
  await page.getByRole('button', { name: new RegExp(article.title) }).click();
  const yes = page.getByRole('button', { name: 'Hữu ích', exact: true });
  const no = page.getByRole('button', { name: 'Không hữu ích', exact: true });
  const totals = page.locator('.qa-vote-total');
  await expect(totals).toHaveText(['0', '0']);
  await yes.click();
  await expect(totals).toHaveText(['1', '0']);
  await yes.click();
  await expect(totals).toHaveText(['0', '0']);
  await expect(yes).toHaveAttribute('aria-pressed', 'false');
  await no.click();
  await expect(totals).toHaveText(['0', '1']);
  await no.click();
  await expect(totals).toHaveText(['0', '0']);
  await expect(no).toHaveAttribute('aria-pressed', 'false');
  expect(fixture.calls.filter(call => call.url.pathname.endsWith('/feedback')).map(call => call.method))
    .toEqual(['POST', 'DELETE', 'POST', 'DELETE']);
});

for (const width of [390, 1366]) {
  test(`Hỏi đáp searches, restores history and changes votes at ${width}px`, async ({ page }) => {
    await page.setViewportSize({ width, height: 900 });
    const fixture = await ticketRoutes(page, 'CUSTOMER', []);
    let feedback = 0;
    let releaseHome = () => {};
    let releaseArticle = () => {};
    const homeGate = new Promise<void>(resolve => { releaseHome = resolve; });
    const articleGate = new Promise<void>(resolve => { releaseArticle = resolve; });
    let release = () => {};
    const gate = new Promise<void>(resolve => { release = resolve; });
    fixture.handle = async (route, url) => {
      if (url.pathname.endsWith('/public-search/cursor')) {
        const q = url.searchParams.get('q');
        if (!q) await homeGate;
        await cursorPayload(route, !q || q === 'TV' ? [article, warranty, returns] : [article]);
      } else if (url.pathname.endsWith('/documents/hdmi')) {
        expect([...url.searchParams]).toEqual([['chunkPage', '0'], ['chunkSize', '1']]);
        await articleGate;
        await payload(route, detail);
      } else if (url.pathname.endsWith('/feedback')) {
        feedback++;
        if (feedback === 1) {
          await gate;
          await fail(route, 500, 'INTERNAL_SERVER_ERROR');
        } else if (feedback === 2) await payload(route, { helpfulCount: 11, notHelpfulCount: 3, myVote: false });
        else await route.fulfill({ status: 204 });
      } else return false;
      return true;
    };
    await openQa(page);
    await expect(page.getByText('Đang tải bài viết…')).toBeVisible();
    await capture(page, 'qa-home-loading', width);
    releaseHome();
    const start = page.getByRole('region', { name: 'Bài viết để bắt đầu' });
    await expect(start.getByRole('heading', { level: 3 })).toHaveText([article.title, warranty.title, returns.title]);
    await expect(start.getByText('12 hữu ích')).toBeVisible();
    await expect(start.getByText('38 lượt xem')).toBeVisible();
    await expect(start.getByText(/Kiểm tra dây cáp và chọn đúng/)).toBeVisible();
    await expect(start.getByText('Hóa đơn', { exact: true })).toBeVisible();
    expect(fixture.calls.some(call => call.url.pathname.endsWith('/public-search/cursor') &&
      !call.url.searchParams.get('q') && call.url.searchParams.get('limit') === '10')).toBe(true);
    await assertLayout(page);
    await capture(page, 'qa-home', width);

    await page.getByRole('group', { name: 'Tìm theo danh mục' }).getByRole('button', { name: 'TV', exact: true }).click();
    await expect(page.getByRole('searchbox')).toHaveValue('TV');
    const results = page.getByRole('region', { name: 'Kết quả tìm kiếm' });
    await expect(results.getByRole('heading', { level: 3 })).toHaveText([article.title]);
    await search(page, 'TV');
    await expect(results.getByRole('heading', { level: 3 })).toHaveText([article.title, warranty.title, returns.title]);
    await page.getByRole('button', { name: 'HDMI', exact: true }).click();
    await expect(page.getByRole('searchbox')).toHaveValue('HDMI');
    expect(fixture.calls.some(call => call.url.searchParams.get('q') === 'TV')).toBe(true);
    await expect(page.getByRole('button', { name: article.title, exact: true })).toBeVisible();
    expect(fixture.calls.some(call => call.url.searchParams.get('q') === 'HDMI')).toBe(true);
    await capture(page, 'qa-results', width);

    const title = page.getByRole('heading', { name: article.title, exact: true, level: 1 });
    const open = () => page.getByRole('button', { name: article.title, exact: true }).click();
    const markdown = page.getByRole('heading', { name: 'Kiểm tra kết nối' });
    await open();
    await expect(page.getByText('Đang tải bài viết…')).toBeVisible();
    await capture(page, 'qa-article-loading', width);
    releaseArticle();
    await expect(markdown).toBeVisible();
    await expect(page.getByText('Đã xem 39 lần')).toBeVisible();
    await expect(page.getByText('Đoạn đã lập chỉ mục')).toHaveCount(0);
    await expect(page.getByRole('button', { name: 'Sửa bài' })).toHaveCount(0);
    await assertLayout(page);
    await capture(page, 'qa-article', width);

    const vote = page.getByRole('group', { name: 'Bài viết có hữu ích?' });
    const yes = vote.getByRole('button', { name: 'Hữu ích', exact: true });
    const no = vote.getByRole('button', { name: 'Không hữu ích', exact: true });
    const totals = vote.locator('.qa-vote-total');
    const reads = () => fixture.calls.filter(call => call.url.pathname.endsWith('/documents/hdmi')).length;
    expect(reads()).toBe(1);
    await expect(yes).toHaveAttribute('aria-pressed', 'true');
    await expect(totals).toHaveText(['12', '2']);
    await expect(yes).toHaveAccessibleDescription('12');
    await no.dblclick();
    await expect(yes).toBeDisabled();
    await expect(vote.getByText('Đang gửi đánh giá…')).toHaveAttribute('role', 'status');
    await capture(page, 'qa-vote-progress', width);
    release();
    await expect(vote.getByRole('alert')).toBeVisible();
    await expect(yes).toHaveAttribute('aria-pressed', 'true');
    await expect(totals).toHaveText(['12', '2']);
    await capture(page, 'qa-vote-error', width);
    await no.click();
    await expect(no).toHaveAttribute('aria-pressed', 'true');
    await expect(totals).toHaveText(['11', '3']);
    await capture(page, 'qa-vote-with-totals', width);
    await yes.click();
    await expect(yes).toHaveAttribute('aria-pressed', 'true');
    await expect(totals).toHaveCount(0);
    await capture(page, 'qa-vote-without-totals', width);
    expect(reads()).toBe(1);
    expect(fixture.calls.filter(call => call.url.pathname.endsWith('/feedback')).map(call => JSON.parse(call.body!)))
      .toEqual([{ helpful: false }, { helpful: false }, { helpful: true }]);

    await page.goBack();
    await expect(page.getByRole('searchbox')).toHaveValue('HDMI');
    await expect(page.getByRole('button', { name: article.title, exact: true })).toBeFocused();
    await page.reload();
    await expect(page.getByRole('searchbox')).toHaveValue('HDMI');
    await page.goForward();
    await expect(markdown).toBeVisible();
    await page.reload();
    await expect(title).toBeVisible();
    await expect(markdown).toBeVisible();
    await page.getByRole('button', { name: 'Tạo yêu cầu hỗ trợ' }).click();
    await expect(page.getByLabel('Tiêu đề', { exact: true })).toHaveValue('HDMI');
  });

  test(`Hỏi đáp retries failed reads and distinguishes empty and unavailable content at ${width}px`, async ({ page }) => {
    await page.setViewportSize({ width, height: width === 390 ? 844 : 768 });
    const fixture = await ticketRoutes(page, 'CUSTOMER', []);
    let homeFails = true;
    let searchFails = true;
    let articleFails = true;
    let articleContent = detail.content;
    fixture.handle = async (route, url) => {
      if (url.pathname.endsWith('/public-search/cursor')) {
        const q = url.searchParams.get('q');
        if (!q && homeFails) await fail(route, 503, 'SERVICE_UNAVAILABLE');
        else if (q === 'Tủ lạnh mất nguồn' && searchFails) await fail(route, 500, 'INTERNAL_SERVER_ERROR');
        else await cursorPayload(route, q === 'HDMI' ? [article, returns, warranty] : []);
      } else if (url.pathname.endsWith('/documents/hdmi')) {
        if (articleFails) await fail(route, 503, 'SERVICE_UNAVAILABLE');
        else await payload(route, { ...detail, content: articleContent });
      } else if (url.pathname.endsWith('/documents/returns')) {
        await fail(route, 404, 'RESOURCE_NOT_FOUND');
      } else return false;
      return true;
    };
    await openQa(page);
    const neutral = page.getByText(/Hiện chưa có bài viết để bắt đầu/);
    const retry = page.getByRole('button', { name: 'Tải lại' });
    await expect(page.getByRole('alert')).toContainText('Không thể tải bài viết.');
    await expect(neutral).toHaveCount(0);
    await expect(page.getByRole('button', { name: 'Tạo yêu cầu hỗ trợ' })).toBeVisible();
    await capture(page, 'qa-home-error', width);
    homeFails = false;
    await retry.click();
    await expect(neutral).toBeVisible();
    await expect(page.getByRole('alert')).toHaveCount(0);

    await search(page, 'Tủ lạnh mất nguồn');
    await expect(page.getByRole('alert')).toContainText('Không thể tìm bài viết.');
    await expect(page.getByRole('button', { name: 'Tạo yêu cầu hỗ trợ' })).toBeVisible();
    await capture(page, 'qa-search-error', width);
    searchFails = false;
    await retry.click();
    await expect(page.getByText('Không tìm thấy bài viết phù hợp.')).toBeVisible();
    await capture(page, 'qa-no-results', width);
    await page.getByRole('button', { name: 'Tạo yêu cầu hỗ trợ' }).click();
    await expect(page.getByLabel('Tiêu đề', { exact: true })).toHaveValue('Tủ lạnh mất nguồn');

    await page.goBack();
    await search(page, '  HDMI  ');
    const open = () => page.getByRole('button', { name: article.title }).click();
    await open();
    const fallback = page.getByText('Hiện chỉ xem được đoạn trích.');
    await expect(fallback).toBeVisible();
    await expect(page.getByText(/Kiểm tra dây cáp và chọn đúng/)).toBeVisible();
    await capture(page, 'qa-article-excerpt', width);
    articleFails = false;
    await retry.click();
    await expect(page.getByRole('heading', { name: 'Kiểm tra kết nối' })).toBeVisible();
    await expect(retry).toHaveCount(0);
    articleContent = null;
    await page.reload();
    await expect(fallback).toBeVisible();
    await expect(retry).toHaveCount(0);
    await page.getByRole('button', { name: 'Quay lại Hỏi đáp' }).click();
    const searches = () => fixture.calls.filter(call => call.url.pathname.endsWith('/public-search/cursor')).length;
    await page.getByRole('button', { name: returns.title }).click();
    const beforeRevocation = searches();
    const unavailable = page.getByRole('alert').filter({ hasText: 'Bài viết không còn khả dụng' });
    await expect(unavailable).toBeVisible();
    await expect(page.getByText(returns.excerpt, { exact: true })).toHaveCount(0);
    await expect(page.getByRole('group', { name: 'Bài viết có hữu ích?' })).toHaveCount(0);
    await capture(page, 'qa-article-error', width);
    await page.getByRole('button', { name: 'Quay lại Hỏi đáp' }).click();
    await expect(page.getByRole('searchbox')).toHaveValue('HDMI');
    await expect(page.getByRole('button', { name: warranty.title })).toBeVisible();
    await expect(page.getByRole('button', { name: returns.title })).toHaveCount(0);
    expect(searches()).toBeGreaterThan(beforeRevocation);
  });
}

test('first article prefills its title and a vote without totals displays only the pressed state', async ({ page }) => {
  const fixture = await ticketRoutes(page, 'CUSTOMER', []);
  fixture.handle = async (route, url) => {
    if (url.pathname.endsWith('/public-search/cursor')) await cursorPayload(route, [warranty]);
    else if (url.pathname.endsWith('/documents/warranty')) await payload(route, documentFixture('warranty', {
      ...warranty, content: 'Dùng số sê-ri ghi trên sản phẩm.', published: true,
    }));
    else if (url.pathname.endsWith('/feedback')) await route.fulfill({ status: 204 });
    else return false;
    return true;
  };
  await openQa(page);
  await page.getByRole('button', { name: warranty.title }).click();
  const yes = page.getByRole('button', { name: 'Hữu ích', exact: true });
  await yes.click();
  await expect(yes).toHaveAttribute('aria-pressed', 'true');
  await expect(page.locator('.qa-vote-total')).toHaveCount(0);
  await page.getByRole('button', { name: 'Hỏi đáp', exact: true }).click();
  await expect(page.getByRole('searchbox', { name: 'Tìm bài viết' })).toBeVisible();
  await page.goBack();
  await expect(yes).toBeVisible();
  await page.getByRole('button', { name: 'Tạo yêu cầu hỗ trợ' }).click();
  await expect(page.getByLabel('Tiêu đề', { exact: true })).toHaveValue(warranty.title);
});

test('returning from an article restores its result focus and list scroll', async ({ page }) => {
  await page.setViewportSize({ width: 390, height: 844 });
  const fixture = await ticketRoutes(page, 'CUSTOMER', []);
  const articles = Array.from({ length: 20 }, (_, index) => ({
    ...article, documentId: `hdmi-${index + 1}`, title: `${article.title} · ${index + 1}`,
  }));
  fixture.handle = async (route, url) => {
    if (url.pathname.endsWith('/public-search/cursor')) {
      const cursor = url.searchParams.get('cursor');
      if (cursor === 'p2') {
        await cursorPayload(route, articles.slice(10, 20), false, null, articles.length);
      } else {
        await cursorPayload(route, articles.slice(0, 10), true, 'p2', articles.length);
      }
    } else if (url.pathname.endsWith('/documents/hdmi-15')) await payload(route, detail);
    else return false;
    return true;
  };
  await openQa(page);
  await expect(page.getByRole('heading', { level: 3 })).toHaveCount(10);
  await page.getByRole('button', { name: 'Tải thêm bài viết' }).click();
  const pane = page.locator('.shell');
  const result = page.getByRole('button', { name: articles[14].title, exact: true });
  await expect(result).toBeVisible();
  const scroll = () => pane.evaluate(element => element.scrollTop);
  await result.scrollIntoViewIfNeeded();
  const listScroll = await scroll();
  expect(listScroll).toBeGreaterThan(0);
  // Chrome rounds fractional offsets: up to a pixel off when saving and again when restoring.
  const atList = () => expect.poll(async () => Math.abs(await scroll() - listScroll)).toBeLessThanOrEqual(2);
  await result.press('Enter');
  await expect(page.getByRole('heading', { name: 'Kiểm tra kết nối' })).toBeVisible();
  expect(await scroll()).toBe(0);
  await page.getByRole('button', { name: 'Quay lại Hỏi đáp' }).press('Enter');
  await expect(result).toBeFocused();
  await atList();
  await page.reload();
  await atList();
  await page.goForward();
  await expect(page.getByRole('heading', { name: 'Kiểm tra kết nối' })).toBeVisible();
  expect(await scroll()).toBe(0);
  await page.goBack();
  await atList();
});

for (const viewport of [{ width: 390, height: 844 }, { width: 1366, height: 768 }]) {
  test(`article reading links receive focus before votes at ${viewport.width}px`, async ({ page }) => {
    await page.setViewportSize(viewport);
    const fixture = await ticketRoutes(page, 'CUSTOMER', []);
    const longContent = '[Tham khảo](https://example.com)\n\n' + 'Hướng dẫn hỗ trợ thiết bị. '.repeat(100);
    fixture.handle = async (route, url) => {
      if (url.pathname.endsWith('/public-search/cursor')) await cursorPayload(route, [article]);
      else if (url.pathname.endsWith('/documents/hdmi')) {
        await payload(route, { ...detail, tags: [], content: longContent });
      } else return false;
      return true;
    };
    await openQa(page);
    await page.getByRole('button', { name: article.title, exact: true }).press('Enter');
    const link = page.getByRole('link', { name: 'Tham khảo' });
    const votes = page.getByRole('group', { name: 'Bài viết có hữu ích?' });
    await expect(link).toBeVisible();
    await page.getByRole('button', { name: 'Quay lại Hỏi đáp' }).focus();
    await page.keyboard.press('Tab');
    await expect(link).toBeFocused();
    await page.keyboard.press('Tab');
    await expect(votes.getByRole('button', { name: 'Hữu ích', exact: true })).toBeFocused();
    await page.keyboard.press('Tab');
    await expect(votes.getByRole('button', { name: 'Không hữu ích', exact: true })).toBeFocused();
    await page.keyboard.press('Tab');
    await expect(page.getByRole('button', { name: 'Tạo yêu cầu hỗ trợ' })).toBeFocused();
  });
}

for (const role of ['AGENT', 'ADMIN'] as const satisfies UserRole[]) {
  test(`${role} can read but sees no customer ticket prompt`, async ({ page }) => {
    const fixture = await ticketRoutes(page, role, []);
    fixture.handle = async (route, url) => {
      if (url.pathname.endsWith('/public-search/cursor')) await cursorPayload(route, [article]);
      else if (url.pathname.endsWith('/documents/hdmi')) await payload(route, detail);
      else return false;
      return true;
    };
    await openQa(page);
    await expect(page.getByRole('heading', { name: 'Bài viết để bắt đầu' })).toBeVisible();
    await expect(page.getByRole('button', { name: 'Tạo yêu cầu hỗ trợ' })).toHaveCount(0);
    await page.getByRole('button', { name: article.title }).click();
    await expect(page.getByRole('heading', { name: 'Kiểm tra kết nối' })).toBeVisible();
    await expect(page.getByRole('button', { name: 'Tạo yêu cầu hỗ trợ' })).toHaveCount(0);
  });
}

test('Hỏi đáp and the customer bar fit at 360, 390, 820, 1366 and 1920 pixels', async ({ page }) => {
  const fixture = await ticketRoutes(page, 'CUSTOMER', []);
  fixture.handle = async (route, url) => {
    if (url.pathname.endsWith('/public-search/cursor')) {
      await cursorPayload(route, [{ ...article, title: article.title.repeat(6), tags: ['Cổng kết nối âm thanh kỹ thuật số'.repeat(6)] }]);
    } else if (url.pathname.endsWith('/documents/hdmi')) await payload(route, { ...detail,
      title: detail.title.repeat(6), content: ['```', 'HDMI'.repeat(90), '```'].join('\n') });
    else return false;
    return true;
  };
  await openQa(page);
  for (const width of [360, 390, 820, 1366, 1920]) {
    await page.setViewportSize({ width, height: 900 });
    await expect(page.getByRole('heading', { name: 'Bài viết để bắt đầu' })).toBeVisible();
    await assertLayout(page);
    if (width === 360) await capture(page, 'qa-customer-nav', width);
    await page.getByRole('button', { name: article.title.repeat(6), exact: true }).click();
    await expect(page.locator('.kb-markdown pre')).toBeVisible();
    await assertLayout(page);
    await page.goBack();
  }
});

test('Hỏi đáp cursor infinite scroll lazy-loads on scroll, deduplicates, and retries failed pages', async ({ page }) => {
  await page.setViewportSize({ width: 1366, height: 768 });
  const fixture = await ticketRoutes(page, 'CUSTOMER', []);
  const all = Array.from({ length: 18 }, (_, index) => ({
    ...article,
    documentId: `cur-${index + 1}`,
    title: `Bài viết hướng dẫn số ${index + 1}`,
  }));
  let failSecondPage = true;
  fixture.handle = async (route, url) => {
    if (!url.pathname.endsWith('/public-search/cursor')) return false;
    const cursor = url.searchParams.get('cursor');
    if (!cursor) {
      await cursorPayload(route, all.slice(0, 10), true, 'c2', all.length);
      return true;
    }
    if (failSecondPage) {
      await fail(route, 503, 'SERVICE_UNAVAILABLE', 'Không thể tải thêm bài viết');
      return true;
    }
    // Intentionally repeat cur-9 and cur-10 to verify client-side cursor deduplication.
    await cursorPayload(route, [...all.slice(8, 10), ...all.slice(10, 18)], false, null, all.length);
    return true;
  };

  await openQa(page);
  await expect(page.locator('.qa-list li')).toHaveCount(10);
  const calls = () => fixture.calls.filter(c => c.url.pathname.endsWith('/public-search/cursor'));
  expect(calls()).toHaveLength(1);

  // Scroll container to trigger intersection observer lazy load.
  await page.locator('.shell').evaluate(el => { el.scrollTop = el.scrollHeight; });
  await expect(page.getByRole('alert')).toContainText('Không thể tải thêm bài viết');
  await expect(page.locator('.qa-list li')).toHaveCount(10);

  failSecondPage = false;
  await page.getByRole('button', { name: 'Thử lại', exact: true }).click();
  await expect(page.locator('.qa-list li')).toHaveCount(18);
  await expect(page.getByText('Đã hiển thị toàn bộ bài viết phù hợp.')).toBeVisible();
  expect(calls().map(c => c.url.searchParams.get('cursor'))).toEqual([null, 'c2', 'c2']);
});
