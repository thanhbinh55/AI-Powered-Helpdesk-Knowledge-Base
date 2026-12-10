import { expect, test } from '@playwright/test';
import { fail, payload, ticketFixture, ticketRoutes } from './fixture';

for (const sameAccount of [true, false]) {
  test(`an expired customer session recovers the reply only for the same account (${sameAccount})`, async ({ page }) => {
    const active = ticketFixture('1', { status: 'IN_PROGRESS' });
    await ticketRoutes(page, 'CUSTOMER', [active]);
    let expired = false;
    const nextId = sameAccount ? 'customer' : 'different-customer';
    const user = { id: nextId, role: 'CUSTOMER', fullName: 'Khách kiểm thử' };
    await page.route('**/users/me', route => expired ? payload(route, user) : route.fallback());
    await page.route('**/auth/refresh', route => expired
      ? fail(route, 401, 'REFRESH_TOKEN_REVOKED') : route.fallback());
    await page.route('**/auth/logout', route => route.fulfill({ status: 204 }));
    await page.route('**/auth/login', route => payload(route, {
      accessToken: 'fixture-only', user,
    }));
    await page.route('**/tickets/1/messages', route => route.request().method() === 'POST'
      ? fail(route, 401, 'UNAUTHORIZED') : route.fallback());

    const open = page.getByRole('button', { name: /HD-0001/ });
    const composer = page.getByRole('textbox', { name: 'Nội dung phản hồi' });
    await page.goto('/');
    await open.click();
    await composer.fill('Phần phản hồi chưa gửi');
    expired = true;
    await page.getByRole('button', { name: 'Gửi phản hồi' }).click();
    await expect(page.getByRole('alert')).toContainText('Phiên đăng nhập đã hết hạn');
    expect(await page.evaluate(() => !window.dispatchEvent(new Event('beforeunload', { cancelable: true })))).toBe(true);
    await page.getByLabel('Email').fill('fixture@example.test');
    await page.getByLabel('Mật khẩu', { exact: true }).fill('fixture-password');
    await page.getByRole('button', { name: 'Đăng nhập', exact: true }).click();
    await open.click();
    await expect(composer).toHaveValue(sameAccount ? 'Phần phản hồi chưa gửi' : '');
  });
}

test('staff drafts stay isolated by ticket and visibility and clear on logout', async ({ page }) => {
  const first = ticketFixture('1', { status: 'IN_PROGRESS', assignedAgentId: 'agent' });
  const second = ticketFixture('2', { status: 'IN_PROGRESS', assignedAgentId: 'agent' });
  await ticketRoutes(page, 'AGENT', [first, second]);
  await page.route('**/auth/logout', route => route.fulfill({ status: 204 }));
  await page.route('**/auth/login', route => payload(route, {
    accessToken: 'fixture-only', user: { id: 'agent', role: 'AGENT', fullName: 'Nhân viên kiểm thử' },
  }));
  const mine = page.getByRole('button', { name: 'Phiếu của tôi' });
  const reply = page.getByRole('textbox', { name: 'Nội dung phản hồi' });
  const note = page.getByRole('textbox', { name: 'Nội dung ghi chú nội bộ' });
  await page.goto('/');
  await mine.click();
  await page.getByRole('button', { name: /^HD-0001/ }).click();
  await reply.fill('Phản hồi phiếu một');
  await page.getByRole('button', { name: 'Ghi chú nội bộ' }).click();
  await note.fill('Ghi chú phiếu một');
  await page.getByRole('button', { name: 'Về danh sách' }).click();
  await page.getByRole('button', { name: /^HD-0002/ }).click();
  await expect(reply).toHaveValue('');
  await page.getByRole('button', { name: /^HD-0001/ }).click();
  await expect(reply).toHaveValue('Phản hồi phiếu một');
  await page.getByRole('button', { name: 'Ghi chú nội bộ' }).click();
  await expect(note).toHaveValue('Ghi chú phiếu một');
  await page.getByRole('button', { name: 'Đăng xuất' }).click();
  await page.getByLabel('Email').fill('fixture@example.test');
  await page.getByLabel('Mật khẩu', { exact: true }).fill('fixture-password');
  await page.getByRole('button', { name: 'Đăng nhập', exact: true }).click();
  await mine.click();
  await page.getByRole('button', { name: /^HD-0001/ }).click();
  await expect(reply).toHaveValue('');
  await page.getByRole('button', { name: 'Ghi chú nội bộ' }).click();
  await expect(note).toHaveValue('');
});

test('unsent text prompts before reloading and is kept only in memory', async ({ page }) => {
  await ticketRoutes(page, 'CUSTOMER', [ticketFixture('1', { status: 'IN_PROGRESS' })]);
  await page.goto('/');
  await page.getByRole('button', { name: /^HD-0001/ }).click();
  const composer = page.getByRole('textbox', { name: 'Nội dung phản hồi' });
  await composer.click();
  await composer.fill('Phản hồi chưa gửi trước khi tải lại');
  let dialogType: string | undefined;
  page.once('dialog', async dialog => {
    dialogType = dialog.type();
    await dialog.accept();
  });
  await page.reload();
  expect(dialogType).toBe('beforeunload');
  await expect(composer).toHaveValue('');
});

test('a late send clears only the submitted ticket and leaves other drafts editable', async ({ page }) => {
  await ticketRoutes(page, 'CUSTOMER', [ticketFixture('1'), ticketFixture('2')]);
  let finishSend!: () => void;
  await page.route('**/tickets/1/messages', async route => {
    if (route.request().method() === 'GET') return route.fallback();
    await new Promise<void>(resolve => { finishSend = resolve; });
    return payload(route, {}, 201);
  });

  const open = (id: string) => page.getByRole('button', { name: new RegExp('^HD-000' + id) });
  const back = page.getByRole('button', { name: 'Về danh sách' });
  const composer = page.getByRole('textbox', { name: 'Nội dung phản hồi' });
  await page.goto('/');
  await open('1').click();
  await composer.fill('Đang gửi từ phiếu một');
  await page.getByRole('button', { name: 'Gửi phản hồi' }).click();
  await expect.poll(() => Boolean(finishSend)).toBe(true);
  await back.click();
  await open('2').click();
  await composer.fill('Đang soạn trên phiếu hai');
  await back.click();
  await open('1').click();
  await expect(composer).toHaveValue('Đang gửi từ phiếu một');
  await expect(composer).toBeDisabled();
  finishSend();
  await expect(composer).toHaveValue('');
  await back.click();
  await open('2').click();
  await expect(composer).toHaveValue('Đang soạn trên phiếu hai');
});

for (const change of ['resolve', 'transfer']) {
  test(`a ${change} stops the reload warning and restores it when editing is possible again`, async ({ page }) => {
    const active = ticketFixture('1', { status: 'IN_PROGRESS', assignedAgentId: 'agent' });
    const state = await ticketRoutes(page, 'AGENT', [active]);
    const refresh = () => page.evaluate(() => document.dispatchEvent(new Event('visibilitychange')));
    const warns = () => page.evaluate(() => !window.dispatchEvent(new Event('beforeunload', { cancelable: true })));
    await page.goto('/');
    await page.getByRole('button', { name: 'Phiếu của tôi' }).click();
    const row = page.getByRole('button', { name: /^HD-0001/ });
    await row.click();
    const draft = page.getByRole('textbox', { name: 'Nội dung phản hồi' });
    await draft.fill('Phản hồi cần giữ trong bộ nhớ');
    expect(await warns()).toBe(true);

    state.tickets = change === 'transfer' ? [] : [{ ...active, status: 'RESOLVED' }];
    await refresh();
    await expect(draft).toHaveCount(0);
    expect(await warns()).toBe(false);

    state.tickets = [active];
    await refresh();
    if (change === 'transfer') await row.click();
    await expect(draft).toHaveValue('Phản hồi cần giữ trong bộ nhớ');
    expect(await warns()).toBe(true);
  });
}
