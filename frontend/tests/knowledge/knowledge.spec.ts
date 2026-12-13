import { expect, test } from '@playwright/test';
import { documentFixture, knowledgeFixture, searchFixture } from './fixture';

test('K04 keeps separate status axes and archives only after confirmation', async ({ page }, testInfo) => {
  const state = await knowledgeFixture(page);
  const row = page.getByRole('row').filter({ hasText: 'Chính sách bảo hành tivi' });
  await expect(row.getByText('Sẵn sàng', { exact: true })).toBeVisible();
  await expect(row.getByText('Chưa công bố', { exact: true })).toBeVisible();
  await row.getByRole('button', { name: 'Công bố', exact: true }).click();
  await expect(row.getByText('ĐÃ CÔNG BỐ', { exact: true })).toBeVisible();
  const archive = row.getByRole('button', { name: 'Lưu trữ', exact: true });
  await archive.click();
  await page.getByRole('dialog').getByRole('button', { name: 'Hủy' }).click();
  await expect(archive).toBeFocused();
  expect(state.documents[0].status).toBe('READY');
  await archive.click();
  await page.getByRole('dialog').getByRole('button', { name: 'Xác nhận lưu trữ' }).click();
  await expect(row.getByText('ĐÃ LƯU TRỮ')).toBeVisible();
  await expect(row.getByText('Sẵn sàng', { exact: true })).toBeVisible();
  expect(state.documents[0].chunks).toHaveLength(6);
  expect(state.errors).toEqual([]);
  await page.screenshot({ path: testInfo.outputPath('ledger.png') });
});

test('K04 paginates through the server and displays loading errors with retry', async ({ page }) => {
  const state = await knowledgeFixture(page, 'ADMIN', Array.from({ length: 8 }, (_, index) => documentFixture(`doc-${index}`, { title: `Tài liệu ${index}` })));
  await expect(page.getByRole('button', { name: 'Trang trước', exact: true })).toBeDisabled();
  await expect(page.getByRole('button', { name: 'Trang 1', exact: true })).toHaveAttribute('aria-current', 'page');
  await page.getByRole('button', { name: 'Trang 2', exact: true }).click();
  await expect(page.getByText('Hiển thị 6–8 trên 8 tài liệu')).toBeVisible();
  await expect(page.getByRole('button', { name: 'Trang sau', exact: true })).toBeDisabled();
  await page.getByRole('button', { name: 'Trang 1', exact: true }).click();
  await expect(page.getByText('Hiển thị 1–5 trên 8 tài liệu')).toBeVisible();
  await page.getByRole('button', { name: 'Trang sau', exact: true }).click();
  await expect(page.getByText('Hiển thị 6–8 trên 8 tài liệu')).toBeVisible();
  state.handle = async (route, url) => {
    if (!url.pathname.endsWith('/documents')) return false;
    await route.fulfill({ status: 503, json: { error: { code: 'INTERNAL_SERVER_ERROR', message: 'Không thể tải sổ tài liệu' } } });
    return true;
  };
  await page.getByRole('button', { name: 'Trang trước', exact: true }).click();
  await expect(page.getByRole('alert')).toContainText('Không thể tải sổ tài liệu');
  state.handle = null;
  await page.getByRole('button', { name: 'Tải lại', exact: true }).click();
  await expect(page.getByText('Hiển thị 1–5 trên 8 tài liệu')).toBeVisible();
});

test('mobile ledger exposes its column names and has touch-sized tag filters', async ({ page }) => {
  await page.setViewportSize({ width: 390, height: 844 });
  const title = 'CHÍNHSÁCHBẢOHÀNH'.repeat(20).slice(0, 200);
  await knowledgeFixture(page, 'ADMIN', [documentFixture('long', { title, tags: ['TV'] })]);
  const table = page.getByRole('table', { name: 'Sổ tài liệu tri thức' });
  const row = table.getByRole('row').filter({ hasText: title });
  await expect(row).toBeVisible();
  for (const name of ['Loại tệp', 'Tài liệu', 'Tải lên', 'Xử lý', 'Công bố', 'Thao tác']) {
    expect.soft(await table.getByRole('columnheader', { name, exact: true }).count(), name).toBe(1);
  }
  const tag = row.getByRole('button', { name: 'TV', exact: true });
  const size = await tag.boundingBox();
  expect.soft(size?.width).toBeGreaterThanOrEqual(44);
  expect.soft(size?.height).toBeGreaterThanOrEqual(44);
  await tag.click();
  await expect(tag).toHaveAttribute('aria-pressed', 'true');
  expect(await row.evaluate(element => element.scrollWidth - element.clientWidth)).toBeLessThanOrEqual(1);
});

test('knowledge and staff screens each expose one main landmark', async ({ page }) => {
  await knowledgeFixture(page);
  const main = page.getByRole('main');
  await expect(main).toHaveCount(1);
  await expect(main.getByRole('heading', { name: 'Quản lý tài liệu' })).toBeVisible();
  await page.getByRole('button', { name: 'Nhân viên', exact: true }).click();
  await expect(main).toHaveCount(1);
  await expect(main.getByRole('heading', { name: 'Nhân viên', exact: true })).toBeVisible();
  await expect(page.locator('main main')).toHaveCount(0);
});

test('K05 rejects unsupported, empty and oversized files before sending a request', async ({ page }) => {
  const state = await knowledgeFixture(page);
  await page.getByRole('button', { name: 'Tải tài liệu lên', exact: true }).click();
  const input = page.locator('input[type=file]');
  await input.setInputFiles({ name: 'bad.exe', mimeType: 'application/octet-stream', buffer: Buffer.from('invalid') });
  await expect(page.getByRole('alert')).toContainText('Chỉ nhận PDF, TXT hoặc MD');
  await input.setInputFiles({ name: 'empty.txt', mimeType: 'text/plain', buffer: Buffer.alloc(0) });
  await expect(page.getByRole('alert')).toContainText('Tệp rỗng');
  await page.getByLabel('Tiêu đề tài liệu', { exact: true }).fill('Tệp đúng giới hạn');
  await input.setInputFiles({ name: 'boundary.txt', mimeType: 'text/plain', buffer: Buffer.alloc(10_485_760, 'a') });
  await expect(page.getByRole('button', { name: 'Tải lên', exact: true })).toBeEnabled();
  await input.setInputFiles({ name: 'large.pdf', mimeType: 'application/pdf', buffer: Buffer.alloc(10_485_761) });
  await expect(page.getByRole('alert')).toContainText('Tệp vượt quá');
  await expect(page.getByRole('button', { name: 'Tải lên', exact: true })).toBeDisabled();
  expect(state.calls.filter(call => call.method === 'POST')).toEqual([]);
});

test('K05 uploads an actual file and waits for READY without automatically publishing', async ({ page }) => {
  const state = await knowledgeFixture(page);
  await page.getByRole('button', { name: 'Tải tài liệu lên', exact: true }).click();
  await page.getByLabel('Tiêu đề tài liệu', { exact: true }).fill('Chính sách bảo hành TV');
  await page.locator('input[type=file]').setInputFiles({ name: 'policy.md', mimeType: 'text/markdown', buffer: Buffer.from('# Policy\nCheck TV power') });
  await expect(page.getByText('< 0,01 MB', { exact: true })).toBeVisible();
  await page.getByRole('button', { name: 'Tải lên', exact: true }).click();
  await expect(page.locator('.kb-document-meta').getByRole('status')).toHaveText('Đang xử lý');
  await expect(page.locator('.kb-document-meta').getByRole('status')).toHaveText('Sẵn sàng', { timeout: 10_000 });
  await expect(page.getByText('Chưa công bố', { exact: true })).toBeVisible();
  const uploads = state.calls.filter(call => call.method === 'POST');
  expect(uploads).toHaveLength(1);
  expect(uploads[0].body).toContain('Check TV power');
  expect(uploads[0].body).toContain('Chính sách bảo hành TV');
  expect(state.documents[0].published).toBe(false);
  expect(state.errors).toEqual([]);
});

test('K05 preserves the form on server MIME errors and blocks duplicate upload clicks', async ({ page }) => {
  const state = await knowledgeFixture(page);
  let release!: () => void;
  const blocked = new Promise<void>(resolve => { release = resolve; });
  state.handle = async (route, url) => {
    if (!url.pathname.endsWith('/documents') || route.request().method() !== 'POST') return false;
    await blocked;
    await route.fulfill({ status: 415, json: { error: { code: 'UNSUPPORTED_FILE_TYPE', message: 'Nội dung PDF không hợp lệ' } } });
    return true;
  };
  await page.getByRole('button', { name: 'Tải tài liệu lên', exact: true }).click();
  await page.getByLabel('Tiêu đề tài liệu', { exact: true }).fill('Giữ tiêu đề');
  await page.locator('input[type=file]').setInputFiles({ name: 'fake.pdf', mimeType: 'application/pdf', buffer: Buffer.from('fake PDF') });
  await page.getByRole('button', { name: 'Tải lên', exact: true }).click();
  await expect(page.getByRole('button', { name: 'Đang tải lên…' })).toBeDisabled();
  await expect(page.getByRole('status').filter({ hasText: 'Đang tải lên…' })).toHaveCount(1);
  await expect(page.getByRole('status').filter({ hasText: 'Đang tải lên…' }).locator('xpath=ancestor::*[@aria-busy="true"]')).toHaveCount(0);
  expect(state.calls.filter(call => call.method === 'POST')).toHaveLength(1);
  release();
  await expect(page.getByRole('alert')).toContainText('Nội dung PDF không hợp lệ');
  await expect(page.getByLabel('Tiêu đề tài liệu', { exact: true })).toHaveValue('Giữ tiêu đề');
  await expect(page.getByText('fake.pdf', { exact: true })).toBeVisible();
});

test('document publishing announces progress and keeps a usable focus position', async ({ page }) => {
  await page.setViewportSize({ width: 390, height: 844 });
  const state = await knowledgeFixture(page);
  let finish!: () => void;
  const pending = new Promise<void>(resolve => { finish = resolve; });
  state.handle = async (route, url) => {
    if (!url.pathname.endsWith('/publish')) return false;
    await pending;
    state.documents[0].published = true;
    await route.fulfill({ json: { data: state.documents[0] } });
    return true;
  };
  await page.getByRole('button', { name: state.documents[0].title }).click();
  const publish = page.getByRole('button', { name: 'Công bố tài liệu', exact: true });
  await publish.press('Enter');
  await expect(publish).toHaveAttribute('aria-disabled', 'true');
  await expect(publish).toBeFocused();
  await expect(page.getByRole('status').filter({ hasText: 'Đang công bố tài liệu…' })).toBeVisible();
  await page.keyboard.press('Enter');
  finish();
  const success = page.getByRole('status').filter({ hasText: 'Đã công bố tài liệu.' });
  await expect(success).toBeFocused();
  await expect(page.getByText('ĐÃ CÔNG BỐ', { exact: true })).toBeVisible();
  expect(state.calls.filter(call => call.url.pathname.endsWith('/publish'))).toHaveLength(1);
});

test('K01/K03 Agent sees semantic results and opens the page containing the selected section', async ({ page }, testInfo) => {
  const document = documentFixture('published', { published: true });
  const state = await knowledgeFixture(page, 'AGENT', [document]);
  state.searchResults = [searchFixture(document, 5)];
  await expect(page.getByRole('button', { name: 'Quản lý tài liệu', exact: true })).toHaveCount(0);
  await page.getByRole('textbox', { name: 'Câu hỏi hoặc từ khóa' }).fill('đổi trả');
  await page.getByRole('button', { name: 'Tìm kiếm', exact: true }).click();
  await expect(page.getByText('Độ phù hợp 91%', { exact: false })).toBeVisible();
  await page.screenshot({ path: testInfo.outputPath('search.png') });
  await page.getByRole('button', { name: 'Đọc tài liệu', exact: true }).click();
  await expect(page.getByText('Hiển thị 5–6 trên 6 đoạn')).toBeVisible();
  await expect(page.locator('.kb-highlighted')).toContainText('Đoạn 6:');
  await expect(page.getByRole('button', { name: 'Lưu trữ tài liệu' })).toHaveCount(0);
  expect(state.calls.some(call => call.url.searchParams.get('chunkPage') === '1')).toBe(true);
  expect(state.errors).toEqual([]);
});

test('K02 shows an empty result and K03 handles sources archived after search', async ({ page }) => {
  const document = documentFixture('published', { published: true });
  const state = await knowledgeFixture(page, 'AGENT', [document]);
  state.searchResults = [];
  const query = page.getByRole('textbox', { name: 'Câu hỏi hoặc từ khóa' });
  await query.fill('tivi');
  await page.getByRole('button', { name: 'Tìm kiếm', exact: true }).click();
  await expect(page.getByText('Không có kết quả phù hợp', { exact: true })).toBeVisible();
  state.searchResults = [searchFixture(document)];
  await page.getByRole('button', { name: 'Tìm kiếm', exact: true }).click();
  await expect(page.getByRole('button', { name: 'Đọc tài liệu', exact: true })).toBeVisible();
  state.documents[0].status = 'ARCHIVED';
  state.documents[0].published = false;
  await page.getByRole('button', { name: 'Đọc tài liệu', exact: true }).click();
  const alert = page.getByRole('alert');
  await expect(alert).toContainText('Tài liệu không còn khả dụng');
  await expect(alert.getByRole('button', { name: 'Tải lại', exact: true })).toHaveCount(0);
  const searches = () => state.calls.filter(call => call.url.searchParams.get('q') === 'tivi').length;
  const detailReads = () => state.calls.filter(call => call.url.pathname.endsWith('/documents/published')).length;
  const previousSearches = searches();
  const previousDetailReads = detailReads();
  state.searchResults = null;
  await alert.getByRole('button', { name: 'Tìm kiếm lại', exact: true }).click();
  await expect(query).toHaveValue('tivi');
  await expect(query).toBeFocused();
  await expect(page.getByText('Không có kết quả phù hợp', { exact: true })).toBeVisible();
  expect(searches()).toBeGreaterThan(previousSearches);
  expect(detailReads()).toBe(previousDetailReads);
});

test('K01 ignores a late response from an older query and renders source HTML as text', async ({ page }) => {
  const document = documentFixture('published', { published: true });
  const state = await knowledgeFixture(page, 'AGENT', [document]);
  let release!: () => void;
  const blocked = new Promise<void>(resolve => { release = resolve; });
  state.handle = async (route, url) => {
    if (!url.pathname.endsWith('/search')) return false;
    if (url.searchParams.get('q') === 'old') {
      await blocked;
      await route.fulfill({ json: { data: [{ ...searchFixture(document), excerpt: 'OLD RESPONSE' }] } }).catch(() => {});
    } else await route.fulfill({ json: { data: [{ ...searchFixture(document), excerpt: '<img src=x onerror=alert(1)>new query' }] } });
    return true;
  };
  const query = page.getByRole('textbox', { name: 'Câu hỏi hoặc từ khóa' });
  const aborted = page.waitForEvent('requestfailed', { predicate: request => new URL(request.url()).searchParams.get('q') === 'old' });
  await query.fill('old');
  await page.getByRole('button', { name: 'Tìm kiếm', exact: true }).click();
  await expect(page.getByText('Đang tìm kiếm…', { exact: true })).toBeVisible();
  await query.fill('new query');
  await page.getByRole('button', { name: 'Tìm kiếm', exact: true }).click();
  await aborted;
  await expect(page.getByText('<img src=x onerror=alert(1)>new query', { exact: true })).toBeVisible();
  release();
  await expect(page.getByText('OLD RESPONSE', { exact: true })).toHaveCount(0);
  await expect(page.locator('.kb-cards img')).toHaveCount(0);
  expect(state.errors).toEqual([]);
});

test('K01 ignores a double-click and Enter for the same pending search', async ({ page }) => {
  const state = await knowledgeFixture(page, 'AGENT');
  let release!: () => void;
  const pending = new Promise<void>(resolve => { release = resolve; });
  state.handle = async (route, url) => {
    if (!url.pathname.endsWith('/search')) return false;
    await pending;
    await route.fulfill({ json: { data: [] } }).catch(() => {});
    return true;
  };
  const searches = () => state.calls.filter(call => call.url.searchParams.get('q') === 'Cáp HDMI');
  const query = page.getByRole('textbox', { name: 'Câu hỏi hoặc từ khóa' });
  const submit = page.getByRole('button', { name: 'Tìm kiếm', exact: true });
  await query.fill('Cáp HDMI');
  await submit.dblclick();
  await expect(page.getByText('Đang tìm kiếm…', { exact: true })).toBeVisible();
  await query.press('Enter');
  release();
  await expect(page.getByText('Không có kết quả phù hợp', { exact: true })).toBeVisible();
  expect(searches()).toHaveLength(1);
  await submit.click();
  await expect.poll(() => searches().length).toBe(2);
});

test('K06 shows scanned PDF failure and preserves the server retry budget', async ({ page }) => {
  const state = await knowledgeFixture(page, 'ADMIN', [documentFixture('scan', {
    status: 'FAILED', attempts: 1, failureCode: 'UNSUPPORTED_SCANNED_PDF',
  })]);
  await page.getByRole('button', { name: 'Xem chi tiết', exact: true }).click();
  await expect(page.getByText(/PDF bản quét chỉ có ảnh chưa được hỗ trợ/)).toBeVisible();
  await expect(page.getByText('Lần thử 1/3', { exact: true })).toBeVisible();
  state.handle = async (route, url) => {
    if (!url.pathname.endsWith('/retry')) return false;
    await route.fulfill({ status: 409, json: { error: { code: 'INGESTION_ATTEMPTS_EXHAUSTED', message: 'Đã hết số lần thử xử lý tài liệu' } } });
    return true;
  };
  await page.getByRole('button', { name: 'Thử lại xử lý', exact: true }).click();
  await expect(page.getByRole('alert')).toContainText('Đã hết số lần thử');
  state.handle = null;
  await page.getByRole('button', { name: 'Thử lại xử lý', exact: true }).click();
  await expect(page.locator('.kb-document-meta .kb-processing')).toHaveText('Sẵn sàng', { timeout: 10_000 });
  expect(state.documents[0].attempts).toBe(2);
  expect(state.documents[0].published).toBe(false);
});

test('K06 renders clear Vietnamese messages for OCR failures', async ({ page }) => {
  await knowledgeFixture(page, 'ADMIN', [
    documentFixture('ocr-no-text', { title: 'Scan trang trang', status: 'FAILED', attempts: 1, failureCode: 'OCR_NO_TEXT' }),
    documentFixture('ocr-limit', { title: 'Scan qua trang', status: 'FAILED', attempts: 1, failureCode: 'OCR_PAGE_LIMIT_EXCEEDED' }),
    documentFixture('ocr-temp', { title: 'Scan loi tam thoi', status: 'FAILED', attempts: 2, failureCode: 'OCR_FAILED' }),
  ]);
  await page.locator('tr', { hasText: 'Scan trang trang' }).getByRole('button', { name: 'Xem chi tiết', exact: true }).click();
  await expect(page.getByText(/Không nhận diện được văn bản từ PDF bản quét/)).toBeVisible();
  await page.getByRole('button', { name: 'Quản lý tài liệu' }).first().click();

  await page.locator('tr', { hasText: 'Scan qua trang' }).getByRole('button', { name: 'Xem chi tiết', exact: true }).click();
  await expect(page.getByText(/vượt quá giới hạn số trang hỗ trợ OCR/)).toBeVisible();
  await page.getByRole('button', { name: 'Quản lý tài liệu' }).first().click();

  await page.locator('tr', { hasText: 'Scan loi tam thoi' }).getByRole('button', { name: 'Xem chi tiết', exact: true }).click();
  await expect(page.getByText(/Nhận diện chữ \(OCR\) thất bại do lỗi tạm thời/)).toBeVisible();
  await expect(page.getByRole('button', { name: 'Thử lại xử lý', exact: true })).toBeEnabled();
});

test('K06 disables retry after the third attempt and archive preserves its sections', async ({ page }) => {
  await knowledgeFixture(page, 'ADMIN', [documentFixture('failed', { status: 'FAILED', attempts: 3 })]);
  await page.getByRole('button', { name: 'Xem chi tiết', exact: true }).click();
  await expect(page.getByRole('button', { name: 'Thử lại xử lý', exact: true })).toBeDisabled();
  await expect(page.getByText('Đã hết 3 lần thử.', { exact: false })).toBeVisible();
  await page.getByRole('button', { name: 'Lưu trữ tài liệu', exact: true }).click();
  await page.getByRole('dialog').getByRole('button', { name: 'Xác nhận lưu trữ' }).click();
  await expect(page.getByText('ĐÃ LƯU TRỮ', { exact: true })).toBeVisible();
  await expect(page.getByText('Sẵn sàng', { exact: true })).toBeVisible();
});

test('polling stops after sixty reads and is cleaned up when leaving the screen', async ({ page }) => {
  await page.clock.install();
  const state = await knowledgeFixture(page, 'ADMIN', [documentFixture('pending', { status: 'PROCESSING', published: false })]);
  const reads = () => state.calls.filter(call => call.method === 'GET' && call.url.pathname.endsWith('/documents')).length;
  await expect(page.locator('.kb-processing')).toHaveText('Đang xử lý');
  for (let index = 0; index < 59; index++) {
    const previous = reads();
    await page.clock.runFor(2000);
    await expect.poll(reads).toBeGreaterThan(previous);
  }
  await expect(page.getByText('Đã tạm dừng cập nhật tự động', { exact: false })).toBeVisible();
  const stopped = reads();
  await page.clock.runFor(10_000);
  expect(reads()).toBe(stopped);
  await page.getByRole('button', { name: 'Kiểm tra lại', exact: true }).click();
  await expect.poll(reads).toBeGreaterThan(stopped);
  await page.getByRole('button', { name: 'Tìm kiếm chính sách', exact: true }).click();
  const left = reads();
  await page.clock.runFor(10_000);
  expect(reads()).toBe(left);
  expect(state.errors).toEqual([]);
});

test('Knowledge content fits a mobile viewport after navigating through the overlay menu', async ({ page }, testInfo) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await knowledgeFixture(page, 'AGENT', [documentFixture('published', { published: true })]);
  await expect(page.getByRole('dialog', { name: 'Menu Clarune' })).toBeHidden();
  await page.getByRole('textbox', { name: 'Câu hỏi hoặc từ khóa' }).fill('tivi');
  await page.getByRole('button', { name: 'Tìm kiếm', exact: true }).click();
  await expect(page.getByRole('button', { name: 'Đọc tài liệu', exact: true })).toBeVisible();
  const overflows = await page.locator('.kb-view').evaluate(element => element.scrollWidth > element.clientWidth + 1);
  expect(overflows).toBe(false);
  await page.screenshot({ path: testInfo.outputPath('mobile.png') });
});

test('browser Back, Forward and reload stay inside the app', async ({ page }) => {
  const state = await knowledgeFixture(page);
  const title = state.documents[0].title;
  const detail = page.getByRole('heading', { level: 1, name: title, exact: true });
  await page.locator('.kb-ledger').getByRole('button', { name: title, exact: true }).click();
  await expect(detail).toBeVisible();
  await page.reload();
  await expect(detail).toBeVisible();
  await page.goBack();
  await expect(page.getByRole('heading', { level: 1, name: 'Quản lý tài liệu' })).toBeVisible();
  await page.goForward();
  await expect(detail).toBeVisible();
});

test('K04 creates a Markdown article with normalized tags and replaces the editor in history', async ({ page }) => {
  const state = await knowledgeFixture(page);
  const content = '# Điều kiện bảo hành\n\n[Hướng dẫn](/)\n\n| Mã | Ý nghĩa |\n|---|---|\n| E1 | Mất tín hiệu |\n\n<img src=x onerror="document.body.dataset.markdownRan=1">';
  await page.getByRole('button', { name: 'Soạn bài mới' }).click();
  const adminNav = page.getByRole('navigation', { name: 'Điều hướng kho chính sách' });
  const save = page.getByRole('button', { name: 'Lưu bài viết' });
  const canUnload = () => page.evaluate(() => window.dispatchEvent(new Event('beforeunload', { cancelable: true })));
  await expect(adminNav).toHaveCount(0);
  expect(await canUnload()).toBe(true);
  await page.getByLabel('Tiêu đề', { exact: true }).fill('  Hướng dẫn bảo hành  ');
  await page.getByLabel('Nội dung Markdown', { exact: true }).fill(content);
  const category = page.getByLabel('Danh mục', { exact: true });
  await expect(category).toHaveJSProperty('required', true);
  await expect(save).toBeDisabled();
  expect(await canUnload()).toBe(false);
  await category.selectOption('Bảo hành');
  await page.getByLabel('Thẻ', { exact: true }).fill(' TV, , khách hàng, tv, KHÁCH HÀNG ');
  const preview = page.getByRole('region', { name: 'Xem trước' });
  await expect(preview.getByRole('heading', { name: 'Điều kiện bảo hành' })).toBeVisible();
  const previewLink = preview.getByRole('link', { name: 'Hướng dẫn' });
  await expect(previewLink).toHaveAttribute('target', '_blank');
  await expect(previewLink).toHaveAttribute('rel', 'noopener noreferrer');
  await expect(preview.getByText('<img src=x', { exact: false })).toBeVisible();
  await expect(preview.getByRole('table').getByRole('columnheader', { name: 'Mã' })).toBeVisible();
  await expect(preview.getByRole('cell', { name: 'Mất tín hiệu' })).toBeVisible();
  await expect(preview.locator('img')).toHaveCount(0);
  await save.click();
  await expect(page.getByRole('heading', { name: 'Hướng dẫn bảo hành' })).toBeVisible();
  await expect(adminNav).toBeVisible();
  expect(await canUnload()).toBe(true);
  await expect(page.getByRole('heading', { name: 'Điều kiện bảo hành' })).toBeVisible();
  await expect(page.getByRole('link', { name: 'Hướng dẫn' })).toHaveAttribute('target', '_blank');
  await expect(page.locator('.kb-article-content img')).toHaveCount(0);
  await expect(page.locator('body')).not.toHaveAttribute('data-markdown-ran');
  const writes = state.calls.filter(call => call.method === 'POST' && call.url.pathname.endsWith('/articles'));
  expect(writes.map(call => JSON.parse(call.body))).toEqual([{ title: 'Hướng dẫn bảo hành', category: 'Bảo hành', tags: ['TV', 'khách hàng'], content }]);
  await page.goBack();
  await expect(page.getByRole('heading', { name: 'Quản lý tài liệu' })).toBeVisible();
  await page.goForward();
  await expect(page.getByRole('heading', { name: 'Hướng dẫn bảo hành' })).toBeVisible();
});

test('article Markdown loads only same-origin images and allows only web and email links', async ({ page }) => {
  await page.route(/^https?:\/\/tracker\.example\//, route => route.abort());
  const content = [
    '![Ảnh ngoài](https://tracker.example/track.png)', '![Ảnh cùng nguồn](/brand/clarune-mark.svg)',
    '![Ảnh ngoài không ghi giao thức](//tracker.example/track.png)',
    '[Liên kết không an toàn](javascript:void%280%29)', '[Tệp FTP](ftp://example.test/guide)',
    '[Trang ngoài](https://example.test/guide)', '[Email](mailto:support@example.test)',
  ].join('\n\n');
  await knowledgeFixture(page, 'ADMIN', [documentFixture('article', { content })]);
  await page.getByRole('button', { name: 'Chính sách bảo hành tivi' }).click();
  const article = page.locator('.kb-article-content');
  await expect(article.getByText('Ảnh ngoài', { exact: true })).toBeVisible();
  await expect(article.getByText('Ảnh ngoài không ghi giao thức', { exact: true })).toBeVisible();
  await expect(article.locator('img')).toHaveCount(1);
  await expect(article.getByRole('img', { name: 'Ảnh cùng nguồn' })).toHaveAttribute('src', '/brand/clarune-mark.svg');
  await expect(article.getByText('Liên kết không an toàn', { exact: true })).toBeVisible();
  await expect(article.getByText('Tệp FTP', { exact: true })).toBeVisible();
  await expect(article.getByRole('link')).toHaveCount(2);
  await expect(article.getByRole('link', { name: 'Trang ngoài' })).toHaveAttribute('rel', 'noopener noreferrer');
  await expect(article.getByRole('link', { name: 'Email' })).toHaveAttribute('href', 'mailto:support@example.test');
});

const twentyTags = Array.from({ length: 20 }, (_, index) => `Thẻ ${index + 1}`);
const tagLimitError = 'Tối đa 20 thẻ, mỗi thẻ tối đa 50 ký tự.';

for (const { name, tags } of [
  { name: '21 unique tags', tags: [...twentyTags, 'Thẻ 21'].join(', ') },
  { name: 'a 51-character tag', tags: 'a'.repeat(51) },
]) {
  test(`article editor blocks saving with ${name}`, async ({ page }) => {
    const state = await knowledgeFixture(page);
    await page.getByRole('button', { name: 'Soạn bài mới' }).click();
    await page.getByLabel('Tiêu đề', { exact: true }).fill('Hướng dẫn bảo hành');
    await page.getByLabel('Danh mục', { exact: true }).selectOption('Bảo hành');
    await page.getByLabel('Nội dung Markdown', { exact: true }).fill('Điều kiện bảo hành');
    const input = page.getByLabel('Thẻ', { exact: true });
    await input.fill(tags);
    await expect(page.getByText(tagLimitError, { exact: true })).toBeVisible();
    await expect(input).toHaveAccessibleDescription(tagLimitError);
    await expect(input).toHaveAttribute('aria-invalid', 'true');
    await expect(page.getByRole('button', { name: 'Lưu bài viết' })).toBeDisabled();
    await input.press('Enter');
    expect(state.calls.some(call => call.method === 'POST' && call.url.pathname.endsWith('/articles'))).toBe(false);
  });
}

test('article editor saves 20 unique tags after removing case-insensitive duplicates', async ({ page }) => {
  const state = await knowledgeFixture(page);
  await page.getByRole('button', { name: 'Soạn bài mới' }).click();
  await page.getByLabel('Tiêu đề', { exact: true }).fill('Hướng dẫn bảo hành');
  await page.getByLabel('Danh mục', { exact: true }).selectOption('Bảo hành');
  await page.getByLabel('Nội dung Markdown', { exact: true }).fill('Điều kiện bảo hành');
  await page.getByLabel('Thẻ', { exact: true }).fill([...twentyTags, ' THẺ 1 ', 'thẻ 20'].join(', '));
  await expect(page.getByText(tagLimitError, { exact: true })).toHaveCount(0);
  await page.getByRole('button', { name: 'Lưu bài viết' }).click();
  await expect(page.getByRole('heading', { name: 'Hướng dẫn bảo hành' })).toBeVisible();
  const writes = state.calls.filter(call => call.method === 'POST' && call.url.pathname.endsWith('/articles'));
  expect(writes.map(call => JSON.parse(call.body).tags)).toEqual([twentyTags]);
});

test('article save failure keeps the draft and both editor exit controls confirm discard', async ({ page }) => {
  const state = await knowledgeFixture(page);
  let release!: () => void;
  const blocked = new Promise<void>(resolve => { release = resolve; });
  state.handle = async (route, url) => {
    if (!url.pathname.endsWith('/articles')) return false;
    await blocked;
    await route.fulfill({ status: 500, json: { error: { code: 'INTERNAL_SERVER_ERROR', message: 'Không thể lưu bài viết.' } } });
    return true;
  };
  await page.getByRole('button', { name: 'Soạn bài mới' }).click();
  const title = page.getByLabel('Tiêu đề', { exact: true });
  const content = page.getByLabel('Nội dung Markdown', { exact: true });
  const save = page.getByRole('button', { name: 'Lưu bài viết' });
  await title.fill('Tiêu đề đang soạn');
  await page.getByLabel('Danh mục', { exact: true }).selectOption('Bảo hành');
  await content.fill('## Nội dung đang soạn');
  await save.click();
  await expect(save).toBeDisabled();
  release();
  await expect(page.getByRole('alert')).toHaveText('Không thể lưu bài viết.');
  await expect(title).toHaveValue('Tiêu đề đang soạn');
  await expect(content).toHaveValue('## Nội dung đang soạn');
  await expect(save).toBeEnabled();
  const dialog = page.getByRole('dialog', { name: 'Bỏ thay đổi?' });
  await page.getByRole('button', { name: 'Hủy', exact: true }).click();
  await dialog.getByRole('button', { name: 'Tiếp tục soạn' }).click();
  await expect(content).toHaveValue('## Nội dung đang soạn');
  await expect.poll(() => page.evaluate(() => sessionStorage.getItem(history.state.knowledge.editorDraftKey))).toContain('Nội dung đang soạn');
  await page.getByRole('button', { name: 'Quay lại', exact: true }).click();
  await dialog.getByRole('button', { name: 'Bỏ thay đổi', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Quản lý tài liệu' })).toBeVisible();
  await page.goForward();
  await expect(title).toHaveValue('');
  await expect(content).toHaveValue('');
});

test('leaving the editor through the menu or browser history keeps the typed article', async ({ page }) => {
  await knowledgeFixture(page);
  await page.getByRole('button', { name: 'Soạn bài mới' }).click();
  const title = page.getByLabel('Tiêu đề', { exact: true });
  await title.fill('Tiêu đề đang soạn');
  await page.getByLabel('Danh mục', { exact: true }).selectOption('Bảo hành');
  await page.getByLabel('Thẻ', { exact: true }).fill('tivi');
  await page.getByLabel('Nội dung Markdown', { exact: true }).fill('Nội dung đang soạn');
  const kept = async () => {
    await expect(title).toHaveValue('Tiêu đề đang soạn');
    await expect(page.getByLabel('Danh mục', { exact: true })).toHaveValue('Bảo hành');
    await expect(page.getByLabel('Thẻ', { exact: true })).toHaveValue('tivi');
    await expect(page.getByLabel('Nội dung Markdown', { exact: true })).toHaveValue('Nội dung đang soạn');
  };
  await page.goBack();
  await expect(page.getByRole('heading', { name: 'Quản lý tài liệu' })).toBeVisible();
  await page.goForward();
  await kept();
  await title.fill('Tiêu đề sửa ngay trước khi đổi mục');
  await page.getByRole('button', { name: 'Nhân viên', exact: true }).click();
  await expect(title).toHaveCount(0);
  await page.goBack();
  await expect(title).toHaveValue('Tiêu đề sửa ngay trước khi đổi mục');
});

test('returning an edit to its original content clears the stored draft', async ({ page }) => {
  await knowledgeFixture(page, 'ADMIN', [documentFixture('article', { content: '# Bản gốc' })]);
  await page.getByRole('button', { name: 'Chính sách bảo hành tivi' }).click();
  await page.getByRole('button', { name: 'Sửa bài', exact: true }).click();
  const content = page.getByLabel('Nội dung Markdown', { exact: true });
  await content.fill('Nội dung tạm');
  await expect.poll(() => page.evaluate(() => sessionStorage.getItem(history.state.knowledge.editorDraftKey))).toContain('Nội dung tạm');
  await content.fill('# Bản gốc');
  await page.goBack();
  await expect(content).toHaveCount(0);
  await page.goForward();
  await expect(content).toHaveValue('# Bản gốc');
  expect(await page.evaluate(() => sessionStorage.getItem(history.state.knowledge.editorDraftKey))).toBeNull();
});

test('K06 loads its article anew for editing and saves the next version', async ({ page }) => {
  const state = await knowledgeFixture(page, 'ADMIN', [documentFixture('article', { content: '# Bản gốc', category: 'Đổi trả', tags: ['TV'], currentVersion: 2 })]);
  await page.getByRole('button', { name: 'Chính sách bảo hành tivi' }).click();
  await expect(page.getByRole('heading', { name: 'Bản gốc' })).toBeVisible();
  Object.assign(state.documents[0], { content: '# Bản mới nhất', currentVersion: 3 });
  await page.getByRole('button', { name: 'Sửa bài', exact: true }).click();
  const content = page.getByLabel('Nội dung Markdown', { exact: true });
  await expect(content).toHaveValue('# Bản mới nhất');
  await expect(page.getByLabel('Danh mục', { exact: true })).toHaveValue('Đổi trả');
  await expect(page.getByLabel('Thẻ', { exact: true })).toHaveValue('TV');
  await content.fill('# Bản đã sửa');
  await page.getByRole('button', { name: 'Lưu bài viết' }).click();
  await expect(page.getByRole('heading', { name: 'Bản đã sửa' })).toBeVisible();
  const update = state.calls.find(call => call.method === 'PUT');
  expect(update?.url.pathname).toBe('/api/v1/knowledge/articles/article');
  expect(JSON.parse(update!.body)).toEqual({ title: 'Chính sách bảo hành tivi', category: 'Đổi trả', tags: ['TV'], content: '# Bản đã sửa', expectedVersion: 3 });
});

test('article editor keeps the draft through conflicts and requires review before another save', async ({ page }) => {
  const state = await knowledgeFixture(page, 'ADMIN', [documentFixture('article', {
    content: '# Bản gốc', category: 'Đổi trả', tags: ['ban-dau'], currentVersion: 1,
  })]);
  await page.getByRole('button', { name: 'Chính sách bảo hành tivi' }).click();
  await page.getByRole('button', { name: 'Sửa bài', exact: true }).click();
  const content = page.getByLabel('Nội dung Markdown', { exact: true });
  const tags = page.getByLabel('Thẻ', { exact: true });
  await content.fill('# Bản của tôi');
  Object.assign(state.documents[0], { currentVersion: 2, content: '# Bản của người khác', tags: ['ban-dau', 'them-boi-b'], status: 'PROCESSING' });
  const save = page.getByRole('button', { name: 'Lưu bài viết' });
  const review = page.getByRole('button', { name: 'Xem phiên bản mới nhất' });
  const accept = page.getByRole('button', { name: 'Giữ bản nháp cho các trường này' });
  const attempts = () => state.calls.filter(call => call.method === 'PUT').map(call => JSON.parse(call.body).expectedVersion);
  await save.click();
  await expect(page.getByRole('alert')).toContainText('Hãy xem phiên bản mới nhất');
  await expect(content).toHaveValue('# Bản của tôi');
  expect(attempts()).toEqual([1]);
  await page.reload();
  await expect(content).toHaveValue('# Bản của tôi');
  await expect(save).toBeDisabled();
  await review.click();
  await expect(page.getByRole('heading', { name: 'Bản của người khác' })).toBeVisible();
  await expect(accept).toHaveAccessibleDescription(/ở các trường sau: Nội dung Markdown\.$/);
  await expect(save).toBeDisabled();
  await accept.click();
  await expect(tags).toHaveValue('ban-dau, them-boi-b');
  expect(attempts()).toEqual([1]);
  Object.assign(state.documents[0], { currentVersion: 3, content: '# Bản mới hơn nữa', tags: ['ban-dau', 'the-moi'] });
  await save.click();
  await expect(page.getByRole('alert')).toContainText('Hãy xem phiên bản mới nhất');
  expect(attempts()).toEqual([1, 2]);
  await page.goBack();
  await page.goForward();
  await expect(content).toHaveValue('# Bản của tôi');
  await expect(save).toBeDisabled();
  await review.click();
  await expect(page.getByRole('heading', { name: 'Bản mới hơn nữa' })).toBeVisible();
  await expect(accept).toHaveAccessibleDescription(/ở các trường sau: Nội dung Markdown\.$/);
  await accept.click();
  await expect(content).toHaveValue('# Bản của tôi');
  await expect(tags).toHaveValue('ban-dau, the-moi');
  await save.click();
  await expect(page.getByRole('heading', { name: 'Bản của tôi' })).toBeVisible();
  expect(attempts()).toEqual([1, 2, 3]);
  expect(state.documents[0].tags).toEqual(['ban-dau', 'the-moi']);
});

test('article editor blocks saving content over 360,000 characters', async ({ page }) => {
  const state = await knowledgeFixture(page);
  await page.getByRole('button', { name: 'Soạn bài mới' }).click();
  await page.getByLabel('Tiêu đề', { exact: true }).fill('Bài quá dài');
  await page.getByLabel('Danh mục', { exact: true }).selectOption('Bảo hành');
  const content = page.getByLabel('Nội dung Markdown', { exact: true });
  await content.fill('a'.repeat(360_000));
  await expect(page.getByRole('button', { name: 'Lưu bài viết' })).toBeEnabled();
  await content.fill('a'.repeat(360_001));
  await expect(content).toHaveAttribute('aria-invalid', 'true');
  await expect(content).toHaveAccessibleDescription(/Nội dung tối đa 360\.000 ký tự/);
  await expect(page.getByRole('button', { name: 'Lưu bài viết' })).toBeDisabled();
  expect(state.calls.some(call => call.method === 'POST' && call.url.pathname.endsWith('/articles'))).toBe(false);
});

test('K04 applies category and tag filters on page zero and distinguishes filtered emptiness', async ({ page }) => {
  const document = documentFixture('article', { category: 'Bảo hành', tags: ['TV phòng khách'] });
  const state = await knowledgeFixture(page, 'ADMIN', [document, ...Array.from({ length: 7 }, (_, index) =>
    documentFixture(`doc-${index}`, { title: `Hướng dẫn ${index}` }))]);
  await page.getByRole('button', { name: 'Trang sau' }).click();
  await expect(page.getByText('Hiển thị 6–8 trên 8 tài liệu')).toBeVisible();
  await page.getByLabel('Danh mục', { exact: true }).selectOption('Bảo hành');
  await page.getByRole('button', { name: 'TV phòng khách' }).click();
  const params = () => state.calls.at(-1)?.url.searchParams;
  await expect.poll(() => [...params()!]).toEqual([['page', '0'], ['size', '5'], ['category', 'Bảo hành'], ['tag', 'TV phòng khách']]);
  const tag = page.getByLabel('Thẻ', { exact: true });
  await expect(tag).toHaveValue('TV phòng khách');
  await tag.fill('  Không khớp  ');
  await tag.press('Enter');
  await expect(page.getByText('Không có tài liệu phù hợp với bộ lọc.')).toBeVisible();
  expect(params()?.get('tag')).toBe('Không khớp');
  await page.getByRole('button', { name: 'Xóa bộ lọc' }).click();
  await expect(page.getByRole('button', { name: 'TV phòng khách' })).toBeVisible();
  expect(params()?.has('tag')).toBe(false);
  expect(params()?.has('category')).toBe(false);
  await tag.fill('TV phòng khách');
  await tag.press('Tab');
  expect(params()?.has('tag')).toBe(false);
  await page.getByRole('button', { name: 'Lọc theo thẻ' }).click();
  await expect.poll(() => params()?.get('tag')).toBe('TV phòng khách');
});

test('K01 highlights separate Vietnamese words in server order and jumps to the selected chunk', async ({ page }) => {
  const first = documentFixture('first', { title: 'Kết quả đầu', category: 'Đổi trả', tags: ['TV'], content: '# Hướng dẫn', published: true });
  const second = documentFixture('second', { title: 'Kết quả sau', published: true });
  const state = await knowledgeFixture(page, 'AGENT', [first, second]);
  state.searchResults = [{ ...searchFixture(first, 5), similarityScore: 0.3, excerpt: 'ĐỔI thiết bị, trả trong 7 ngày.' }, searchFixture(second)];
  await page.getByRole('textbox', { name: 'Câu hỏi hoặc từ khóa' }).fill('đổi trả trong 7');
  await page.getByRole('button', { name: 'Tìm kiếm', exact: true }).click();
  const cards = page.locator('.kb-cards article');
  await expect(cards.getByRole('heading')).toHaveText(['Kết quả đầu', 'Kết quả sau']);
  await expect(cards.first().locator('.kb-excerpt strong')).toHaveText(['ĐỔI', 'trả']);
  await expect(cards.first().getByText('Đổi trả', { exact: true })).toBeVisible();
  await expect(cards.first().getByText('TV', { exact: true })).toBeVisible();
  await cards.first().getByRole('button', { name: 'Đọc tài liệu' }).click();
  await expect(page.locator('.kb-highlighted')).toBeInViewport();
  await expect(page.locator('.kb-highlighted')).toContainText('Đoạn 6:');
  await expect(page.getByRole('button', { name: 'Sửa bài', exact: true })).toHaveCount(0);
});

test('staff search highlights only the first 20 distinct query words', async ({ page }) => {
  const words = Array.from({ length: 21 }, (_, index) => `mục${index + 1}`);
  const document = documentFixture('article', { published: true });
  const state = await knowledgeFixture(page, 'AGENT', [document]);
  state.searchResults = [{ ...searchFixture(document), excerpt: words.join(' ') }];
  const query = [words[0].toUpperCase(), words[0], ...words.slice(1)].join(' | ');
  await page.getByRole('textbox', { name: 'Câu hỏi hoặc từ khóa' }).fill(query);
  await page.getByRole('button', { name: 'Tìm kiếm', exact: true }).click();
  await expect(page.locator('.kb-excerpt strong')).toHaveText(words.slice(0, 20));
});

for (const viewport of [{ width: 1366, height: 768 }, { width: 390, height: 844 }]) {
  test(`search keeps long results within the pane and preserves keyboard focus at ${viewport.width}px`, async ({ page }) => {
    await page.setViewportSize(viewport);
    const title = 'CHÍNHSÁCHBẢOHÀNH'.repeat(20).slice(0, 200);
    await knowledgeFixture(page, 'AGENT', [documentFixture('long', { title, published: true })]);
    const query = page.getByRole('textbox', { name: 'Câu hỏi hoặc từ khóa' });
    const submit = page.getByRole('button', { name: 'Tìm kiếm', exact: true });
    await query.fill('HDMI');
    await query.press('Enter');
    await expect(page.getByRole('heading', { name: title, exact: true })).toBeVisible();
    for (const selector of ['.kb-view', '.kb-document-card', '.kb-side-panel']) {
      const overflow = await page.locator(selector).evaluate(element => element.scrollWidth - element.clientWidth);
      expect.soft(overflow, selector).toBeLessThanOrEqual(1);
    }
    await expect(query).toBeFocused();
    await page.keyboard.press('Tab');
    await expect(submit).toBeFocused();
    await query.press('Enter');
    await expect(page.getByRole('heading', { name: title, exact: true })).toBeVisible();
    await expect(query).toBeFocused();
  });
}

test('K06 loads versions lazily, recovers from errors and expands Markdown in newest-first order', async ({ page }) => {
  const state = await knowledgeFixture(page, 'ADMIN', [documentFixture('article', { content: 'Nội dung mới', viewCount: 0 })]);
  const versionsCalls = () => state.calls.filter(call => call.url.pathname.endsWith('/versions'));
  state.handle = async (route, url) => {
    if (!url.pathname.endsWith('/versions')) return false;
    await route.fulfill({ status: 404, body: '' });
    return true;
  };
  await page.getByRole('button', { name: 'Chính sách bảo hành tivi' }).click();
  await expect(page.locator('.kb-document-meta').getByText('LƯỢT XEM')).toBeVisible();
  await expect(page.locator('.kb-document-meta').getByText('0', { exact: true })).toBeVisible();
  expect(versionsCalls()).toHaveLength(0);
  await page.getByRole('tab', { name: 'Lịch sử phiên bản' }).click();
  await expect(page.getByRole('alert')).toContainText('Không tìm thấy dữ liệu yêu cầu.');
  expect(versionsCalls()).toHaveLength(1);
  state.handle = null;
  await page.getByRole('button', { name: 'Tải lại' }).click();
  await expect(page.getByText('Chưa có phiên bản nào.')).toBeVisible();
  await page.getByRole('tab', { name: 'Nội dung' }).click();
  await expect(page.getByText('Nội dung mới', { exact: true })).toBeVisible();
  expect(versionsCalls()).toHaveLength(2);

  state.versions = [{ versionNumber: 1, title: 'Bản đầu', createdAt: '2026-12-06T08:00:00Z' },
    { versionNumber: 2, title: 'Bản cập nhật', createdAt: '2026-12-07T08:00:00Z', createdByName: 'Người biên tập', content: '## Bản đã lưu\n\n[Điều khoản](/)' }];
  await page.reload();
  await page.getByRole('tab', { name: 'Nội dung' }).focus();
  await page.keyboard.press('ArrowRight');
  const panel = page.getByRole('tabpanel', { name: 'Lịch sử phiên bản' });
  await expect(panel.getByRole('listitem').first()).toContainText('Phiên bản 2 · Bản cập nhật');
  await expect(panel.getByText('Người biên tập', { exact: false })).toBeVisible();
  await expect(panel.getByRole('heading', { name: 'Bản đã lưu' })).toBeHidden();
  await panel.getByText('Phiên bản 2 · Bản cập nhật').click();
  await expect(panel.getByRole('heading', { name: 'Bản đã lưu' })).toBeVisible();
  await expect(panel.getByRole('link', { name: 'Điều khoản' })).toHaveAttribute('target', '_blank');
});

test('ledger filters and expanded document versions survive Back, Forward and reload', async ({ page }) => {
  const document = documentFixture('article', { category: 'Điện thoại', tags: ['OLED'], content: 'Bản hiện tại' });
  const state = await knowledgeFixture(page, 'ADMIN', [document, documentFixture('other', { title: 'Tài liệu khác' })]);
  state.versions = [{ versionNumber: 1, title: 'Bản đầu', createdAt: '2026-12-06T08:00:00Z', content: 'Nội dung phiên bản đầu' }];
  const category = page.getByLabel('Danh mục', { exact: true });
  const tag = page.getByLabel('Thẻ', { exact: true });
  const open = page.getByRole('button', { name: document.title, exact: true });
  const tab = page.getByRole('tab', { name: 'Lịch sử phiên bản' });
  const versionContent = page.getByText('Nội dung phiên bản đầu', { exact: true });
  await category.selectOption('Điện thoại');
  await page.getByRole('button', { name: 'OLED', exact: true }).click();
  await open.click();
  await tab.click();
  await page.getByText('Phiên bản 1 · Bản đầu', { exact: true }).click();
  await expect(versionContent).toBeVisible();
  await page.goBack();
  await expect(category).toHaveValue('Điện thoại');
  await expect(tag).toHaveValue('OLED');
  await page.reload();
  await expect(category).toHaveValue('Điện thoại');
  await expect(tag).toHaveValue('OLED');
  await expect(page.getByRole('button', { name: 'Tài liệu khác' })).toHaveCount(0);
  await page.goForward();
  await expect(tab).toHaveAttribute('aria-selected', 'true');
  await expect(versionContent).toBeVisible();
  await page.reload();
  await expect(tab).toHaveAttribute('aria-selected', 'true');
  await expect(versionContent).toBeVisible();
});

test('K04 and K06 show article views and K06 keeps evaluation read-only', async ({ page }) => {
  const state = await knowledgeFixture(page, 'ADMIN', [documentFixture('article', {
    content: 'Hướng dẫn', published: true, viewCount: 38, helpfulCount: 12, notHelpfulCount: 2,
    category: 'TV', tags: ['HDMI', 'Âm thanh'],
  })]);
  await expect(page.locator('.kb-ledger').getByText(/· 38 lượt xem/)).toBeVisible();
  await page.getByRole('button', { name: 'Chính sách bảo hành tivi' }).click();
  const meta = page.locator('.kb-document-meta');
  await expect(meta.getByText('LƯỢT XEM')).toBeVisible();
  await expect(meta.getByText('38', { exact: true })).toBeVisible();
  await expect(meta.getByText('HỮU ÍCH', { exact: true })).toBeVisible();
  await expect(meta.getByText('12 / 14 lượt')).toBeVisible();
  await expect(meta.getByText('TV', { exact: true })).toBeVisible();
  await expect(meta.getByText('HDMI', { exact: true })).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Bài viết có hữu ích?' })).toHaveCount(0);
  await expect(page.getByRole('button', { name: 'Có', exact: true })).toHaveCount(0);
  expect(state.calls.some(call => call.url.pathname.endsWith('/feedback'))).toBe(false);
});

test('legacy published document exposes its indexed sections without article labels', async ({ page }) => {
  const state = await knowledgeFixture(page, 'ADMIN', [documentFixture('legacy', { published: true })]);
  await page.getByRole('button', { name: 'Chính sách bảo hành tivi' }).click();
  await expect(page.getByRole('heading', { name: 'Đoạn đã lập chỉ mục' })).toBeVisible();
  await expect(page.getByRole('tab')).toHaveCount(0);
  await expect(page.getByText('LƯỢT XEM')).toHaveCount(0);
  await expect(page.getByText('Bài viết có hữu ích?')).toHaveCount(0);
  await expect(page.getByRole('button', { name: 'Sửa bài', exact: true })).toHaveCount(0);
  expect(state.calls.some(call => /\/(versions|feedback)$/.test(call.url.pathname))).toBe(false);
});


test('UPLOAD with V7 metadata keeps its indexed sections without web article history', async ({ page }) => {
  const document = documentFixture('upload-v7', { published: true, content: null, category: null, tags: [],
    viewCount: 5, helpfulCount: 0, notHelpfulCount: 0, myVote: null });
  const state = await knowledgeFixture(page, 'ADMIN', [document]);
  await page.getByRole('button', { name: document.title, exact: true }).click();
  await expect(page.locator('.kb-excerpt').first()).toBeVisible();
  await expect(page.getByRole('tab', { name: 'Lịch sử phiên bản', exact: true })).toHaveCount(0);
  await expect(page.getByRole('button', { name: 'Sửa bài', exact: true })).toHaveCount(0);
  expect(state.calls.some(call => /\/(versions|feedback)$/.test(call.url.pathname))).toBe(false);
});

test('logging out from the editor leaves no article draft in session storage', async ({ page }) => {
  await knowledgeFixture(page);
  await page.route('**/api/v1/auth/logout', route => route.fulfill({ status: 204 }));
  await page.getByRole('button', { name: 'Soạn bài mới' }).click();
  await page.getByLabel('Nội dung Markdown', { exact: true }).fill('## Nội dung chưa lưu');
  await expect.poll(() => page.evaluate(() => sessionStorage.getItem(history.state.knowledge.editorDraftKey))).toContain('Nội dung chưa lưu');
  const menu = page.getByRole('button', { name: 'Mở menu', exact: true });
  if (await menu.isVisible()) await menu.click();
  await page.getByRole('button', { name: 'Đăng xuất' }).first().click();
  await expect.poll(() => page.evaluate(() => Object.keys(sessionStorage).filter(key => key.startsWith('kb-article-draft:')))).toEqual([]);
});

test('a corrupt stored draft opens an empty editor instead of crashing', async ({ page }) => {
  await knowledgeFixture(page);
  await page.getByRole('button', { name: 'Soạn bài mới' }).click();
  await page.getByLabel('Nội dung Markdown', { exact: true }).fill('## Bản nháp');
  await expect.poll(() => page.evaluate(() => sessionStorage.getItem(history.state.knowledge.editorDraftKey))).toContain('Bản nháp');
  await page.evaluate(() => sessionStorage.setItem(history.state.knowledge.editorDraftKey, '{hỏng'));
  await page.reload();
  await expect(page.getByLabel('Nội dung Markdown', { exact: true })).toHaveValue('');
});

for (const viewport of [{ width: 1366, height: 768 }, { width: 1440, height: 900 }]) {
  test(`K04 fits 5 documents and numbered pagination cleanly within 1 viewport at ${viewport.width}x${viewport.height}`, async ({ page }) => {
    await page.setViewportSize(viewport);
    const docs = Array.from({ length: 12 }, (_, index) => documentFixture(`ledger-${index}`, {
      title: `Chính sách bảo hành và đổi trả thiết bị gia dụng số ${index + 1}`,
      category: index % 2 === 0 ? 'Bảo hành' : 'Đổi trả',
      tags: ['HDMI', `Tag-${index + 1}`],
      published: index % 2 === 1,
      viewCount: 120 + index,
    }));
    await knowledgeFixture(page, 'ADMIN', docs);
    await expect(page.getByText('Hiển thị 1–5 trên 12 tài liệu')).toBeVisible();
    await expect(page.locator('.kb-ledger tbody tr')).toHaveCount(5);
    const view = page.locator('.kb-view');
    await expect.poll(() => view.evaluate(el => el.scrollHeight <= el.clientHeight)).toBe(true);
    await expect(view.evaluate(el => el.scrollWidth <= el.clientWidth)).resolves.toBe(true);
    const footerBox = await page.locator('.cl-pagination').boundingBox();
    expect(footerBox).not.toBeNull();
    expect(footerBox!.y + footerBox!.height).toBeLessThanOrEqual(viewport.height);
  });
}
