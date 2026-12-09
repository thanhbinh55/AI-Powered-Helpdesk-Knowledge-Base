import { expect, Page, test } from '@playwright/test';
import { writeFileSync } from 'node:fs';

/** Logs in through the real form; access tokens stay in the test process and application memory. */
async function login(page: Page, email: string, password: string) {
  page.setDefaultTimeout(15_000);
  await page.goto('/');
  await page.locator('#login-email').fill(email);
  await page.locator('#login-password').fill(password);
  const pending = page.waitForResponse(response => new URL(response.url()).pathname === '/api/v1/auth/login' && response.request().method() === 'POST');
  await page.getByRole('button', { name: 'Đăng nhập', exact: true }).click();
  const response = await pending;
  expect(response.status()).toBe(200);
  return (await response.json()).data.accessToken as string;
}

/** Captures only Knowledge JSON, never authentication headers, cookies or credentials. */
async function action(page: Page, path: string, method: string, click: () => Promise<void>) {
  const pending = page.waitForResponse(response => new URL(response.url()).pathname === path && response.request().method() === method);
  await click();
  const response = await pending;
  return { status: response.status(), body: await response.json() };
}

test('SCRUM-69 authoring, customer votes, version history and archive use the real backend', async ({ page, browser, request }, testInfo) => {
  test.setTimeout(180_000);
  const email = process.env.KNOWLEDGE_SMOKE_EMAIL;
  const password = process.env.KNOWLEDGE_SMOKE_PASSWORD;
  if (!email || !password) throw new Error('Set KNOWLEDGE_SMOKE_EMAIL/PASSWORD for an isolated backend with the PR #36 frontend.');
  const stamp = Date.now();
  const title = `SCRUM-69 TV · ${stamp}`;
  const revisedTitle = `${title} · v2`;
  const original = '# TV không lên nguồn\nHDMI: kiểm tra nguồn điện theo hướng dẫn v1.';
  const revised = '# TV đã cập nhật\nHDMI: hướng dẫn kiểm tra mới của phiên bản v2.';
  const errors: string[] = [];
  page.on('pageerror', error => errors.push(error.message));
  const adminToken = await login(page, email, password);
  const adminHeaders = { Authorization: `Bearer ${adminToken}` };
  const customerEmail = `ka-authoring-customer-${stamp}@example.test`;
  const agentEmail = `ka-authoring-agent-${stamp}@example.test`;
  expect((await request.post('/api/v1/auth/register', { data: { fullName: 'Customer Knowledge Smoke', email: customerEmail, password, confirmPassword: password } })).status()).toBe(201);
  expect((await request.post('/api/v1/admin/agents', { headers: adminHeaders, data: { fullName: 'Agent Knowledge Smoke', email: agentEmail, password } })).status()).toBe(201);
  await page.getByRole('button', { name: 'Kho chính sách', exact: true }).click();
  await page.getByRole('button', { name: 'Soạn bài mới', exact: true }).click();
  await page.getByLabel('Tiêu đề', { exact: true }).fill(title);
  await page.getByLabel('Danh mục', { exact: true }).selectOption('TV');
  await page.getByLabel('Thẻ', { exact: true }).fill('TV, HDMI');
  await page.getByLabel('Nội dung Markdown', { exact: true }).fill(original);
  const created = await action(page, '/api/v1/knowledge/articles', 'POST', () => page.getByRole('button', { name: 'Lưu bài viết', exact: true }).click());
  expect(created.status).toBe(202);
  expect(created.body.data).toMatchObject({ title, category: 'TV', tags: ['TV', 'HDMI'], viewCount: 0, status: 'UPLOADED', published: false });
  const id = created.body.data.id as string;
  const path = `/api/v1/knowledge/documents/${id}`;
  await expect(page.getByRole('button', { name: 'Công bố tài liệu', exact: true })).toBeVisible({ timeout: 30_000 });
  const published = await action(page, `${path}/publish`, 'POST', () => page.getByRole('button', { name: 'Công bố tài liệu', exact: true }).click());
  expect(published.status).toBe(200);
  expect(published.body.data).toMatchObject({ status: 'READY', published: true });
  await page.screenshot({ path: testInfo.outputPath('admin-published.png') });

  const upload = await request.post('/api/v1/knowledge/documents', { headers: adminHeaders, multipart: {
    title: `Internal HDMI · ${stamp}`, file: { name: 'internal.md', mimeType: 'text/markdown', buffer: Buffer.from('HDMI internal warranty policy') },
  } });
  expect(upload.status()).toBe(202);
  const uploadId = (await upload.json()).data.id;
  const uploadPath = `/api/v1/knowledge/documents/${uploadId}`;
  await expect.poll(async () => (await (await request.get(uploadPath, { headers: adminHeaders })).json()).data.status).toBe('READY');
  expect((await request.post(`${uploadPath}/publish`, { headers: adminHeaders })).status()).toBe(200);

  const contextOptions = { baseURL: new URL(page.url()).origin, viewport: { width: 1440, height: 900 } };
  const customerContext = await browser.newContext(contextOptions);
  const agentContext = await browser.newContext(contextOptions);
  try {
    const customer = await customerContext.newPage();
    const agent = await agentContext.newPage();
    customer.on('pageerror', error => errors.push(error.message));
    agent.on('pageerror', error => errors.push(error.message));
    const customerToken = await login(customer, customerEmail, password);
    const customerHeaders = { Authorization: `Bearer ${customerToken}` };
    const agentToken = await login(agent, agentEmail, password);
    const agentHeaders = { Authorization: `Bearer ${agentToken}` };
    await customer.getByRole('button', { name: 'Hỏi đáp', exact: true }).click();
    await expect(customer.getByRole('button', { name: title, exact: true })).toBeVisible();
    await customer.getByLabel('Tìm bài viết', { exact: true }).fill('HDMI');
    const found = await action(customer, '/api/v1/knowledge/public-search', 'GET', () => customer.getByRole('button', { name: 'Tìm kiếm', exact: true }).click());
    expect(found.status).toBe(200);
    expect(found.body.data.map((item: { documentId: string }) => item.documentId)).toEqual([id]);
    expect(Object.keys(found.body.data[0]).sort()).toEqual(['documentId', 'title', 'excerpt', 'category', 'tags', 'viewCount', 'updatedAt', 'helpfulCount', 'notHelpfulCount', 'myVote'].sort());
    const opened = await action(customer, path, 'GET', () => customer.getByRole('button', { name: title, exact: true }).click());
    expect(opened.body.data).toMatchObject({ content: original, helpfulCount: 0, notHelpfulCount: 0, myVote: null });
    await expect(customer.getByText('HDMI: kiểm tra nguồn điện theo hướng dẫn v1.', { exact: true })).toBeVisible();
    const positive = await action(customer, `${path}/feedback`, 'POST', () => customer.getByRole('button', { name: 'Hữu ích', exact: true }).click());
    expect(positive.body.data).toEqual({ helpfulCount: 1, notHelpfulCount: 0, myVote: true });
    const negative = await action(customer, `${path}/feedback`, 'POST', () => customer.getByRole('button', { name: 'Không hữu ích', exact: true }).click());
    expect(negative.body.data).toEqual({ helpfulCount: 0, notHelpfulCount: 1, myVote: false });
    await expect(customer.getByRole('button', { name: 'Không hữu ích', exact: true })).toHaveAttribute('aria-pressed', 'true');

    const deniedUpload = await request.get(uploadPath, { headers: customerHeaders });
    const deniedHistory = await request.get(`${path}/versions`, { headers: customerHeaders });
    const deniedVote = await request.post(`${uploadPath}/feedback`, { headers: customerHeaders, data: { helpful: true } });
    expect(deniedUpload.status()).toBe(404);
    expect(deniedHistory.status()).toBe(403);
    expect(deniedVote.status()).toBe(404);
    const internal = await request.get('/api/v1/knowledge/search', { headers: agentHeaders, params: { q: 'HDMI internal warranty policy' } });
    expect((await internal.json()).data.map((item: { documentId: string }) => item.documentId)).toContain(uploadId);

    await page.getByRole('button', { name: 'Sửa bài', exact: true }).click();
    await page.getByLabel('Tiêu đề', { exact: true }).fill(revisedTitle);
    await page.getByLabel('Nội dung Markdown', { exact: true }).fill(revised);
    const updated = await action(page, `/api/v1/knowledge/articles/${id}`, 'PUT', () => page.getByRole('button', { name: 'Lưu bài viết', exact: true }).click());
    expect(updated.status).toBe(202);
    expect(updated.body.data.published).toBe(false);
    expect((await request.get(path, { headers: customerHeaders })).status()).toBe(404);
    expect((await request.post(`${path}/feedback`, { headers: customerHeaders, data: { helpful: true } })).status()).toBe(404);
    await expect(page.getByRole('button', { name: 'Công bố tài liệu', exact: true })).toBeVisible({ timeout: 30_000 });
    const republished = await action(page, `${path}/publish`, 'POST', () => page.getByRole('button', { name: 'Công bố tài liệu', exact: true }).click());
    expect(republished.status).toBe(200);
    const history = await action(page, `${path}/versions`, 'GET', () => page.getByRole('tab', { name: 'Lịch sử phiên bản', exact: true }).click());
    expect(history.status).toBe(200);
    expect(history.body.data.map((version: { versionNumber: number }) => version.versionNumber)).toEqual([2, 1]);
    expect(history.body.data.map((version: { content: string }) => version.content)).toEqual([revised, original]);
    expect(Object.keys(history.body.data[0]).sort()).toEqual(['versionNumber', 'title', 'content', 'createdByName', 'createdAt'].sort());
    expect((await request.get(`${path}/versions`, { headers: agentHeaders })).status()).toBe(200);
    await page.locator('summary').filter({ hasText: 'Phiên bản 2' }).click();
    await page.screenshot({ path: testInfo.outputPath('admin-history.png') });
    await customer.getByRole('button', { name: /Quay lại/ }).click();
    await customer.getByRole('button', { name: revisedTitle, exact: true }).click();
    await expect(customer.getByText('HDMI: hướng dẫn kiểm tra mới của phiên bản v2.', { exact: true })).toBeVisible();
    await expect(customer.getByRole('button', { name: 'Không hữu ích', exact: true })).toHaveAttribute('aria-pressed', 'true');
    const restored = await action(customer, `${path}/feedback`, 'POST', () => customer.getByRole('button', { name: 'Hữu ích', exact: true }).click());
    expect(restored.body.data).toEqual({ helpfulCount: 1, notHelpfulCount: 0, myVote: true });
    await customer.screenshot({ path: testInfo.outputPath('customer-v2-vote.png') });
    await page.getByRole('button', { name: 'Lưu trữ tài liệu', exact: true }).click();
    const archived = await action(page, `${path}/archive`, 'POST', () => page.getByRole('dialog').getByRole('button', { name: 'Xác nhận lưu trữ', exact: true }).click());
    expect(archived.body.data).toMatchObject({ status: 'ARCHIVED', published: false });
    await expect(page.locator('.kb-processing-archived')).toHaveText('Lưu trữ');
    await expect(page.getByText('Chưa công bố', { exact: true })).toBeVisible();
    await page.screenshot({ path: testInfo.outputPath('admin-archived-axes.png') });
    expect((await request.get(path, { headers: customerHeaders })).status()).toBe(404);
    expect((await request.post(`${path}/feedback`, { headers: customerHeaders, data: { helpful: false } })).status()).toBe(404);
    const emptyResponse = await request.get('/api/v1/knowledge/public-search', { headers: customerHeaders, params: { q: 'HDMI', limit: 20 } });
    const empty = await emptyResponse.json();
    expect(empty).toEqual({ data: [] });
    await customer.getByRole('button', { name: /Quay lại/ }).click();
    await expect(customer.getByText('Không tìm thấy bài viết phù hợp.', { exact: true })).toBeVisible();
    await customer.screenshot({ path: testInfo.outputPath('customer-archived-empty.png') });
    expect((await request.get(`${path}/versions`, { headers: adminHeaders })).status()).toBe(200);
    expect(errors).toEqual([]);
    writeFileSync(testInfo.outputPath('contract-samples.json'), JSON.stringify({ created, published, publicSearch: found, detail: opened,
      positive, negative, updated, republished, history, restored, archived, empty,
      security: { upload: { status: deniedUpload.status(), body: await deniedUpload.json() }, history: { status: deniedHistory.status(), body: await deniedHistory.json() },
        vote: { status: deniedVote.status(), body: await deniedVote.json() } } }, null, 2));
  } finally {
    await customerContext.close();
    await agentContext.close();
  }
});
