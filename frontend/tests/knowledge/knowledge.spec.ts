import { expect, test } from '@playwright/test';
import { documentFixture, knowledgeFixture, searchFixture } from './fixture';

test('K04 keeps separate status axes and archives only after confirmation', async ({ page }, testInfo) => {
  const state = await knowledgeFixture(page);
  const row = page.getByRole('row').filter({ hasText: 'Chính sách bảo hành tivi' });
  await expect(row.getByText('Sẵn sàng', { exact: true })).toBeVisible();
  await expect(row.getByText('Chưa công bố', { exact: true })).toBeVisible();
  await row.getByRole('button', { name: 'Công bố', exact: true }).click();
  await expect(row.getByText('ĐÃ CÔNG BỐ', { exact: true })).toBeVisible();
  await row.getByRole('button', { name: 'Lưu trữ', exact: true }).click();
  await page.getByRole('dialog').getByRole('button', { name: 'Hủy' }).click();
  expect(state.documents[0].status).toBe('READY');
  await row.getByRole('button', { name: 'Lưu trữ', exact: true }).click();
  await page.getByRole('dialog').getByRole('button', { name: 'Xác nhận lưu trữ' }).click();
  await expect(row.locator('.kb-processing-archived')).toHaveText('Lưu trữ');
  await expect(row.getByText('Chưa công bố', { exact: true })).toBeVisible();
  expect(state.documents[0].chunks).toHaveLength(6);
  expect(state.errors).toEqual([]);
  await page.screenshot({ path: testInfo.outputPath('ledger.png') });
});

test('K04 paginates through the server and displays loading errors with retry', async ({ page }) => {
  const state = await knowledgeFixture(page, 'ADMIN', Array.from({ length: 8 }, (_, index) => documentFixture(`doc-${index}`, { title: `Tài liệu ${index}` })));
  await expect(page.getByRole('button', { name: 'Trang trước', exact: true })).toBeDisabled();
  await page.getByRole('button', { name: 'Trang sau', exact: true }).click();
  await expect(page.getByText('Hiển thị 8–8 trên 8 tài liệu')).toBeVisible();
  await expect(page.getByRole('button', { name: 'Trang sau', exact: true })).toBeDisabled();
  state.handle = async (route, url) => {
    if (!url.pathname.endsWith('/documents')) return false;
    await route.fulfill({ status: 503, json: { error: { code: 'INTERNAL_SERVER_ERROR', message: 'Không thể tải sổ tài liệu' } } });
    return true;
  };
  await page.getByRole('button', { name: 'Trang trước', exact: true }).click();
  await expect(page.getByRole('alert')).toContainText('Không thể tải sổ tài liệu');
  state.handle = null;
  await page.getByRole('button', { name: 'Tải lại', exact: true }).click();
  await expect(page.getByText('Hiển thị 1–7 trên 8 tài liệu')).toBeVisible();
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
  await expect(page.locator('.kb-document-meta .kb-processing')).toHaveText('Sẵn sàng', { timeout: 10_000 });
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
  expect(state.calls.filter(call => call.method === 'POST')).toHaveLength(1);
  release();
  await expect(page.getByRole('alert')).toContainText('Nội dung PDF không hợp lệ');
  await expect(page.getByLabel('Tiêu đề tài liệu', { exact: true })).toHaveValue('Giữ tiêu đề');
  await expect(page.getByText('fake.pdf', { exact: true })).toBeVisible();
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
  await expect(page.getByRole('alert')).toContainText('Tài liệu không còn khả dụng');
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

test('K06 disables retry after the third attempt and archive preserves its sections', async ({ page }) => {
  await knowledgeFixture(page, 'ADMIN', [documentFixture('failed', { status: 'FAILED', attempts: 3 })]);
  await page.getByRole('button', { name: 'Xem chi tiết', exact: true }).click();
  await expect(page.getByRole('button', { name: 'Thử lại xử lý', exact: true })).toBeDisabled();
  await expect(page.getByText('Đã hết 3 lần thử.', { exact: false })).toBeVisible();
  await page.getByRole('button', { name: 'Lưu trữ tài liệu', exact: true }).click();
  await page.getByRole('dialog').getByRole('button', { name: 'Xác nhận lưu trữ' }).click();
  await expect(page.locator('.kb-processing-archived')).toHaveText('Lưu trữ');
  await expect(page.getByText('Chưa công bố', { exact: true })).toBeVisible();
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
