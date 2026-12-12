import { randomUUID } from 'node:crypto';
import { readFile } from 'node:fs/promises';
import { expect, Page, test } from '@playwright/test';

test('a customer corrects an invalid attachment and downloads the original image', async ({ page, request }) => {
  const email = `attachment-${randomUUID()}@example.test`;
  const password = randomUUID() + 'Aa1!';
  const registered = await request.post('/api/v1/auth/register', {
    data: { email, password, confirmPassword: password, fullName: 'Khách kiểm thử' },
  });
  expect(registered.status()).toBe(201);
  await page.goto('/');
  await page.locator('#login-email').fill(email);
  await page.locator('#login-password').fill(password);
  await page.getByRole('button', { name: 'Đăng nhập', exact: true }).click();
  await page.getByRole('button', { name: 'Tạo yêu cầu mới' }).click();
  await page.getByLabel('Tiêu đề', { exact: true }).fill('Màn hình bị sọc');
  await page.getByLabel('Mô tả vấn đề').fill('Màn hình có sọc ngang khi bật nguồn.');
  const input = page.getByLabel('Tệp đính kèm', { exact: true });
  const submit = page.getByRole('button', { name: 'Gửi yêu cầu' });
  await input.setInputFiles({ name: 'ảnh.txt', mimeType: 'text/plain', buffer: Buffer.from('text') });
  await expect(submit).toBeDisabled();
  await page.getByRole('button', { name: 'Gỡ tệp' }).click();
  await expect(submit).toBeEnabled();
  const image = { name: 'màn hình.png', mimeType: 'image/png' };
  await input.setInputFiles({ ...image, buffer: Buffer.from('invalid') });
  await submit.click();
  await expect(page.getByRole('alert')).toContainText('PNG');
  const buffer = Buffer.from('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=', 'base64');
  await input.setInputFiles({ ...image, buffer });
  await submit.click();
  await expect(page.getByText(image.name, { exact: true })).toBeVisible();
  const downloading = page.waitForEvent('download');
  await page.getByRole('button', { name: 'Tải tệp' }).click();
  const download = await downloading;
  expect(download.suggestedFilename()).toBe(image.name);
  expect(await readFile(await download.path())).toEqual(buffer);
});

// Run against a disposable database with the same admin fixture as the Knowledge real-API suite.
test('two Agents open one ticket, then claim it in order from separate browsers', async ({ browser, page, request, baseURL }) => {
  const adminEmail = process.env.KNOWLEDGE_SMOKE_EMAIL;
  const adminPassword = process.env.KNOWLEDGE_SMOKE_PASSWORD;
  if (!adminEmail || !adminPassword) throw new Error('Configure the disposable admin fixture before running real API tests.');

  const fixture = randomUUID();
  const password = randomUUID() + 'Aa1!';
  async function loginToken(email: string, password: string) {
    const res = await request.post('/api/v1/auth/login', { data: { email, password } });
    expect(res.status()).toBe(200);
    return (await res.json()).data.accessToken as string;
  }
  const admin = { Authorization: 'Bearer ' + await loginToken(adminEmail, adminPassword) };
  const emails = [`first-${fixture}@example.test`, `second-${fixture}@example.test`];
  for (const email of emails) {
    const res = await request.post('/api/v1/admin/agents', { headers: admin, data: { email, password, fullName: 'Claim test Agent' } });
    expect(res.status()).toBe(201);
  }
  const email = `customer-${fixture}@example.test`;
  const registered = await request.post('/api/v1/auth/register', { data: { email, password, confirmPassword: password, fullName: 'Claim test Customer' } });
  expect(registered.status()).toBe(201);
  const subject = 'Kiểm thử nhận phiếu ' + fixture;
  const created = await request.post('/api/v1/tickets', {
    headers: { Authorization: 'Bearer ' + await loginToken(email, password) },
    data: { subject, description: 'Kiểm tra hai nhân viên mở cùng một phiếu.' },
  });
  expect(created.status()).toBe(201);
  const ticket = (await created.json()).data;
  const path = '/api/v1/tickets/' + ticket.id;
  async function openTicket(agentPage: Page, agentEmail: string) {
    await agentPage.goto('/');
    await agentPage.locator('#login-email').fill(agentEmail);
    await agentPage.locator('#login-password').fill(password);
    await agentPage.getByRole('button', { name: 'Đăng nhập', exact: true }).click();
    await agentPage.getByRole('button').filter({ hasText: subject }).click();
    await expect(agentPage.getByRole('button', { name: 'Nhận xử lý', exact: true })).toBeVisible();
  }
  async function clickClaim(agentPage: Page) {
    const result = agentPage.waitForResponse(r => r.request().method() === 'POST' && r.url().endsWith(path + '/claim'));
    await agentPage.getByRole('button', { name: 'Nhận xử lý', exact: true }).click();
    return result;
  }
  const secondContext = await browser.newContext({ baseURL });
  try {
    const second = await secondContext.newPage();
    await Promise.all([openTicket(page, emails[0]), openTicket(second, emails[1])]);
    expect((await clickClaim(page)).status()).toBe(200);
    const late = await clickClaim(second);
    expect(late.status()).toBe(409);
    expect((await late.json()).error.code).toBe('TICKET_ALREADY_CLAIMED');
    await expect(second.getByRole('dialog', { name: 'Yêu cầu đã có nhân viên khác tiếp nhận' })).toBeVisible();
    await second.getByRole('button', { name: 'Về hàng đợi' }).click();
    await expect(second.getByRole('heading', { name: 'Phiếu chưa nhận' })).toBeVisible();
    await expect(second.getByRole('button').filter({ hasText: subject })).toHaveCount(0);
    const events = await request.get(path + '/events', { headers: admin });
    expect(events.status()).toBe(200);
    expect((await events.json()).data.filter((e: { eventType: string }) => e.eventType === 'CLAIMED')).toHaveLength(1);
  } finally {
    await secondContext.close();
  }
});
