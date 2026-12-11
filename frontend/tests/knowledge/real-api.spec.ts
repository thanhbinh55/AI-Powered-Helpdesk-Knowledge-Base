import { expect, Page, test } from '@playwright/test';
import path from 'node:path';
import { readFileSync } from 'node:fs';

for (const viewport of [{ width: 1366, height: 768 }, { width: 390, height: 844 }]) {
  test(`Title-only conflict preserves the other admin's body and tags at ${viewport.width}px`, async ({ page, request }, testInfo) => {
    const { email, password } = smokeAccount();
    const secondEmail = process.env.KNOWLEDGE_SMOKE_SECOND_ADMIN_EMAIL;
    test.skip(!secondEmail, 'Set KNOWLEDGE_SMOKE_SECOND_ADMIN_EMAIL to an independent admin.');
    await page.setViewportSize(viewport);
    await page.goto('/');
    const token = await login(page, email, password);
    const headers = { Authorization: `Bearer ${token}` };
    const secondLogin = await request.post('/api/v1/auth/login', { data: { email: secondEmail, password } });
    expect(secondLogin.status()).toBe(200);
    const secondToken = (await secondLogin.json()).data.accessToken;

    const title = `Bài kiểm thử xung đột ${Date.now()}`;
    const content = 'Nội dung chung của bài thử nghiệm.';
    await page.getByRole('button', { name: 'Soạn bài mới', exact: true }).click();
    await page.getByLabel('Tiêu đề', { exact: true }).fill(title);
    await page.getByLabel('Danh mục', { exact: true }).selectOption('Bảo hành');
    await page.getByLabel('Thẻ', { exact: true }).fill('ban-dau');
    await page.getByLabel('Nội dung Markdown', { exact: true }).fill(content);
    const save = page.getByRole('button', { name: 'Lưu bài viết', exact: true });
    const created = page.waitForResponse(response => response.url().endsWith('/knowledge/articles') && response.request().method() === 'POST');
    await save.click();
    const createdResponse = await created;
    expect(createdResponse.status()).toBe(202);
    const { id } = (await createdResponse.json()).data;
    await page.getByRole('button', { name: 'Sửa bài', exact: true }).click();
    const editedTitle = `${title} · tiêu đề của A`;
    await page.getByLabel('Tiêu đề', { exact: true }).fill(editedTitle);

    const remoteContent = 'Nội dung quan trọng được quản trị viên B cập nhật.';
    const remoteTags = ['ban-dau', 'them-boi-b'];
    const updated = await request.put(`/api/v1/knowledge/articles/${id}`, {
      headers: { Authorization: `Bearer ${secondToken}` },
      data: { title, category: 'Bảo hành', content: remoteContent, tags: remoteTags, expectedVersion: 1 },
    });
    expect(updated.status()).toBe(202);
    expect((await updated.json()).data.currentVersion).toBe(2);

    await save.click();
    await page.getByRole('button', { name: 'Xem phiên bản mới nhất' }).click();
    await page.getByRole('button', { name: 'Tiếp tục với bản nháp' }).click();
    const saved = page.waitForResponse(response => response.url().endsWith(`/knowledge/articles/${id}`) && response.request().method() === 'PUT');
    await save.click();
    expect((await saved).status()).toBe(202);
    const persisted = await request.get(`/api/v1/knowledge/documents/${id}`, { headers });
    expect(persisted.ok()).toBe(true);
    expect((await persisted.json()).data).toMatchObject({
      currentVersion: 3, title: editedTitle, content: remoteContent, tags: remoteTags,
    });
    await expect(page.getByText('Đã lưu thay đổi.', { exact: true })).toBeVisible();
    await page.screenshot({ path: testInfo.outputPath('merged-article.png') });
  });
}

function smokeAccount() {
  const email = process.env.KNOWLEDGE_SMOKE_EMAIL;
  const password = process.env.KNOWLEDGE_SMOKE_PASSWORD;
  if (!email || !password) throw new Error('Set KNOWLEDGE_SMOKE_EMAIL and KNOWLEDGE_SMOKE_PASSWORD for the disposable test DB.');
  return { email, password };
}

/** Uses the real login form and JWT session, then opens Knowledge through the application navigation. */
async function login(page: Page, email: string, password: string) {
  await page.locator('#login-email').fill(email);
  await page.locator('#login-password').fill(password);
  const response = page.waitForResponse(response => response.url().endsWith('/api/v1/auth/login') && response.request().method() === 'POST');
  await page.getByRole('button', { name: 'Đăng nhập', exact: true }).click();
  const result = await response;
  expect(result.status()).toBe(200);
  await page.locator('.shell').waitFor();
  const menu = page.getByRole('button', { name: 'Mở menu', exact: true });
  if (await menu.isVisible()) await menu.click();
  await page.getByRole('button', { name: 'Kho chính sách', exact: true }).click();
  return (await result.json()).data.accessToken as string;
}

/** Runs against an explicitly configured disposable backend; every request uses the real API. */
test('Admin uploads, Agent reads a published source, and Admin archives it through the UI', async ({ page, request }, testInfo) => {
  test.setTimeout(120_000);
  const { email, password } = smokeAccount();
  const errors: string[] = [];
  page.on('pageerror', error => errors.push(error.message));
  const search = async (query: string) => {
    const searchTab = page.getByRole('button', { name: 'Tìm kiếm chính sách', exact: true });
    if (await searchTab.isVisible()) await searchTab.click();
    await page.getByRole('textbox', { name: 'Câu hỏi hoặc từ khóa' }).fill(query);
    await page.getByRole('button', { name: 'Tìm kiếm', exact: true }).click();
  };
  await page.goto('/');
  const adminToken = await login(page, email, password);
  const agentEmail = `knowledge-smoke-${Date.now()}@example.test`;
  const created = await request.post('/api/v1/admin/agents', {
    headers: { Authorization: `Bearer ${adminToken}` },
    data: { fullName: 'Nhân viên kiểm thử Knowledge', email: agentEmail, password },
  });
  expect(created.ok()).toBe(true);
  await page.getByRole('button', { name: 'Tải tài liệu lên', exact: true }).click();
  const title = `Chính sách điện tử · UI smoke ${Date.now()}`;
  await page.getByLabel('Tiêu đề tài liệu', { exact: true }).fill(title);
  // Hash-based mock embeddings require the exact same text; use a single-line corpus paragraph.
  const corpus = readFileSync(path.resolve('../crawler/corpus/electronics-faq-policy/bao-hanh-iphone-apple.md'), 'utf8');
  const paragraph = corpus.split(/\r?\n/).find(line => line.startsWith('Apple áp dụng thời hạn'));
  expect(paragraph).toBeTruthy();
  await page.locator('input[type=file]').setInputFiles({ name: 'bao-hanh-iphone-apple.txt', mimeType: 'text/plain', buffer: Buffer.from(paragraph!) });
  await page.screenshot({ path: testInfo.outputPath('upload.png') });
  const uploaded = page.waitForResponse(response => response.url().endsWith('/api/v1/knowledge/documents') && response.request().method() === 'POST');
  await page.getByRole('button', { name: 'Tải lên', exact: true }).click();
  expect((await uploaded).status()).toBe(202);
  await expect(page.locator('.kb-document-meta .kb-processing')).toHaveText('Sẵn sàng', { timeout: 30_000 });
  await expect(page.getByText('Chưa công bố', { exact: true })).toBeVisible();
  await page.getByRole('button', { name: 'Công bố tài liệu', exact: true }).click();
  await expect(page.getByText('ĐÃ CÔNG BỐ', { exact: true })).toBeVisible();
  const query = (await page.locator('.kb-excerpt').first().innerText()).trim();
  expect(query).toBe(paragraph);
  await page.screenshot({ path: testInfo.outputPath('detail.png') });
  await search(query);
  await expect(page.getByRole('button', { name: 'Đọc tài liệu', exact: true }).first()).toBeVisible();
  await page.screenshot({ path: testInfo.outputPath('search.png') });
  await page.getByRole('button', { name: 'Đăng xuất', exact: true }).click();
  await login(page, agentEmail, password);
  await expect(page.getByRole('button', { name: 'Quản lý tài liệu', exact: true })).toHaveCount(0);
  await search(query);
  await page.getByRole('button', { name: 'Đọc tài liệu', exact: true }).first().click();
  await expect(page.locator('.kb-highlighted .kb-excerpt')).toHaveText(query);
  await expect(page.getByRole('button', { name: 'Lưu trữ tài liệu', exact: true })).toHaveCount(0);
  await page.getByRole('button', { name: 'Đăng xuất', exact: true }).click();
  await login(page, email, password);
  await page.locator('.kb-ledger').getByRole('button', { name: title, exact: true }).click();
  await page.getByRole('button', { name: 'Lưu trữ tài liệu', exact: true }).click();
  await page.getByRole('dialog').getByRole('button', { name: 'Xác nhận lưu trữ' }).click();
  await expect(page.getByText('ĐÃ LƯU TRỮ', { exact: true })).toBeVisible();
  await expect(page.locator('.kb-excerpt').first()).toHaveText(query);
  await page.screenshot({ path: testInfo.outputPath('archived.png') });
  await search(query);
  await expect(page.getByText('Không có kết quả phù hợp', { exact: true })).toBeVisible();
  expect(errors).toEqual([]);
});

/** Full Markdown corpus is uploaded through the UI; exact multiline queries use the HTTP API in mock mode. */
test('Full corpus Markdown reaches READY and remains retrievable only until archive', async ({ page, request }, testInfo) => {
  test.setTimeout(120_000);
  const { email, password } = smokeAccount();
  await page.goto('/');
  const token = await login(page, email, password);
  const headers = { Authorization: `Bearer ${token}` };
  await page.getByRole('button', { name: 'Tải tài liệu lên', exact: true }).click();
  await page.getByLabel('Tiêu đề tài liệu', { exact: true }).fill(`Corpus đầy đủ ${Date.now()}`);
  await page.locator('input[type=file]').setInputFiles(path.resolve('../crawler/corpus/electronics-faq-policy/bao-hanh-iphone-apple.md'));
  const response = page.waitForResponse(response => response.url().endsWith('/api/v1/knowledge/documents') && response.request().method() === 'POST');
  await page.getByRole('button', { name: 'Tải lên', exact: true }).click();
  const upload = await response;
  expect(upload.status()).toBe(202);
  const id = (await upload.json()).data.id;
  const documentPath = `/api/v1/knowledge/documents/${id}`;
  await expect(page.locator('.kb-document-meta .kb-processing')).toHaveText('Sẵn sàng', { timeout: 30_000 });
  const before = (await (await request.get(documentPath, { headers })).json()).data;
  expect(before.published).toBe(false);
  expect(before.chunkCount).toBeGreaterThan(1);
  expect(before.chunks.every((chunk: { pageNumber: number | null }) => chunk.pageNumber === null)).toBe(true);
  const source = before.chunks[0];
  await page.getByRole('button', { name: 'Công bố tài liệu', exact: true }).click();
  await expect(page.getByText('ĐÃ CÔNG BỐ', { exact: true })).toBeVisible();
  const searchOptions = { headers, params: { q: source.content, limit: '1' } };
  const found = await request.get('/api/v1/knowledge/search', searchOptions);
  expect(found.status()).toBe(200);
  const results = (await found.json()).data;
  expect(results).toHaveLength(1);
  expect(results[0].chunkId).toBe(source.id);
  expect(results[0].documentId).toBe(id);
  expect(results[0].similarityScore).toBeGreaterThan(0.99);
  await page.screenshot({ path: testInfo.outputPath('full-corpus-detail.png') });
  await page.getByRole('button', { name: 'Lưu trữ tài liệu', exact: true }).click();
  await page.getByRole('dialog').getByRole('button', { name: 'Xác nhận lưu trữ' }).click();
  await expect(page.getByText('ĐÃ LƯU TRỮ', { exact: true })).toBeVisible();
  const after = (await (await request.get(documentPath, { headers })).json()).data;
  expect(after.status).toBe('ARCHIVED');
  expect(after.published).toBe(false);
  expect(after.archivedAt).toBeTruthy();
  expect(after.chunkCount).toBe(before.chunkCount);
  expect((await (await request.get('/api/v1/knowledge/search', searchOptions)).json()).data).toEqual([]);
  await page.getByRole('button', { name: 'Tìm kiếm chính sách', exact: true }).click();
  await page.getByRole('textbox', { name: 'Câu hỏi hoặc từ khóa' }).fill('bảo hành iPhone');
  await page.getByRole('button', { name: 'Tìm kiếm', exact: true }).click();
  await expect(page.getByText('Không có kết quả phù hợp', { exact: true })).toBeVisible();
});
