import { expect, test } from '@playwright/test';

test('registration maps validation errors to fields and shows the email cooldown', async ({ page }) => {
  await page.clock.install();
  await page.route('**/api/v1/auth/refresh', route => route.fulfill({ status: 401 }));
  let submissions = 0;
  await page.route('**/api/v1/auth/register', route => {
    submissions++;
    expect(route.request().postDataJSON()).toEqual({ fullName: 'Khách Hàng', email: 'khach@example.com' });
    if (submissions === 1) return route.fulfill({ status: 400, json: { error: {
      code: 'VALIDATION_FAILED', message: 'Lỗi chung', details: { email: 'Địa chỉ email không hợp lệ' },
    } } });
    if (submissions === 2) return route.fulfill({ status: 429, headers: { 'Retry-After': '25' } });
    if (submissions === 3) return route.fulfill({ status: 429, headers: { 'Retry-After': '3' },
      json: { error: { code: 'AUTH_RATE_LIMITED', details: { emailCheckBusy: true } } } });
    return route.fulfill({ status: 202, json: { data: { retryAfterSeconds: 3 } } });
  });
  let resends = 0;
  await page.route('**/api/v1/auth/resend-verification', route => {
    resends++;
    return route.fulfill({ status: 202, json: { data: { retryAfterSeconds: 2 } } });
  });
  await page.goto('/');
  await page.getByRole('button', { name: 'Đăng ký', exact: true }).click();
  await page.getByLabel('Họ và tên').fill('Khách Hàng');
  await page.getByLabel('Email', { exact: true }).fill('khach@example.com');
  const submit = page.getByRole('button', { name: 'Gửi email xác minh' });
  await submit.click();
  await expect(page.getByLabel('Email', { exact: true })).toHaveAttribute('aria-invalid', 'true');
  await expect(page.getByRole('alert')).toHaveText('Địa chỉ email không hợp lệ');
  await submit.click();
  await expect(page.getByRole('alert')).toContainText('25 giây');
  await submit.click();
  await expect(page.getByRole('alert')).toHaveText('Dịch vụ kiểm tra email đang bận. Hãy thử lại sau 3 giây.');
  await submit.click();
  await expect(page.getByRole('heading', { name: 'Kiểm tra hộp thư' })).toBeVisible();
  await expect(page.getByRole('status')).toContainText('hết thời gian chờ');
  const countdown = page.getByRole('button', { name: /^Gửi lại liên kết \([1-3]s\)$/ });
  await expect(countdown).toBeDisabled();
  expect(resends).toBe(0);
  await page.clock.fastForward(3_250);
  const resend = page.getByRole('button', { name: 'Gửi lại liên kết', exact: true });
  await expect(resend).toBeEnabled();
  await resend.click();
  await expect(page.getByRole('button', { name: /^Gửi lại liên kết \([12]s\)$/ })).toBeDisabled();
  expect(resends).toBe(1);
  await expect(page.getByLabel('Email', { exact: true })).toHaveValue('khach@example.com');
  await page.getByRole('button', { name: 'Sửa email', exact: true }).click();
  await expect(page.getByLabel('Họ và tên')).toHaveValue('Khách Hàng');
  await expect(page.getByLabel('Email', { exact: true })).toBeEditable();
});

for (const [action, title, passwordLabel] of [
  ['verify-email', 'Hoàn tất đăng ký', 'Mật khẩu'],
  ['reset-password', 'Đặt lại mật khẩu', 'Mật khẩu mới'],
] as const) {
  test(`email action ${action} submits only after confirmation`, async ({ page }) => {
    const token = 'a'.repeat(43);
    const password = crypto.randomUUID().slice(0, 8);
    let submissions = 0;
    await page.route(`**/api/v1/auth/${action}`, route => {
      submissions++;
      expect(route.request().method()).toBe('POST');
      expect(route.request().postDataJSON()).toEqual({ token, password, confirmPassword: password });
      return route.fulfill({ status: 204 });
    });
    await page.goto(`/#${action}=${token}`);
    await expect(page.getByRole('heading', { name: title })).toBeVisible();
    if (action === 'verify-email') {
      await expect(page.getByText('Mật khẩu mới')).toHaveCount(0);
    }
    expect(new URL(page.url()).hash).toBe('');
    expect(submissions).toBe(0);
    const passwordInput = page.getByLabel(passwordLabel, { exact: true });
    const confirmInput = page.getByLabel('Nhập lại mật khẩu', { exact: true });
    await expect(passwordInput).toHaveAttribute('type', 'password');
    await page.getByRole('button', { name: 'Hiện mật khẩu', exact: true }).click();
    await expect(passwordInput).toHaveAttribute('type', 'text');
    await page.getByRole('button', { name: 'Ẩn mật khẩu', exact: true }).click();
    await expect(passwordInput).toHaveAttribute('type', 'password');
    const save = page.getByRole('button', { name: 'Lưu mật khẩu' });
    await passwordInput.fill(password.slice(0, -1));
    await confirmInput.fill(password.slice(0, -1));
    await save.click();
    await expect(page.getByRole('alert')).toContainText('ít nhất 8 ký tự');
    expect(submissions).toBe(0);
    await passwordInput.fill(password);
    await confirmInput.fill(password);
    await save.click();
    await expect(page.getByRole('status')).toContainText('đã được');
    expect(submissions).toBe(1);
  });
}

for (const viewport of [{ width: 1366, height: 768 }, { width: 390, height: 844 }]) {
  test(`email action screens fit without overflow at ${viewport.width}px`, async ({ page }) => {
    await page.setViewportSize(viewport);
    await page.route('**/api/v1/auth/refresh', route => route.fulfill({ status: 401 }));
    await page.route('**/api/v1/auth/register', route => route.fulfill({ status: 202, json: { data: { retryAfterSeconds: 60 } } }));

    await page.goto('/');
    await page.getByRole('button', { name: 'Đăng ký', exact: true }).click();
    await page.getByLabel('Họ và tên').fill('Khách Hàng');
    await page.getByLabel('Email', { exact: true }).fill('khach@example.com');
    await page.getByRole('button', { name: 'Gửi email xác minh' }).click();
    await expect(page.getByRole('heading', { name: 'Kiểm tra hộp thư', exact: true })).toBeVisible();
    await expect(page.getByRole('main')).toHaveCount(1);
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= document.documentElement.clientWidth)).toBe(true);

    await page.goto('about:blank');
    await page.goto(`/#verify-email=${'a'.repeat(43)}`);
    await expect(page.getByRole('heading', { name: 'Hoàn tất đăng ký', exact: true })).toBeVisible();
    await expect(page.getByRole('main')).toHaveCount(1);
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= document.documentElement.clientWidth)).toBe(true);
  });
}

test('an expired registration link never claims the email is verified', async ({ page }) => {
  await page.route('**/api/v1/auth/verify-email', route => route.fulfill({
    status: 400, json: { error: { code: 'INVALID_REQUEST', message: 'Liên kết hết hạn' } },
  }));
  await page.goto('/#verify-email=' + 'a'.repeat(43));
  const password = page.getByLabel('Mật khẩu', { exact: true });
  await expect(password).toBeVisible();
  const verified = page.getByText(/đã được xác minh/i);
  await expect(verified).toHaveCount(0);
  const value = crypto.randomUUID().slice(0, 8);
  await password.fill(value);
  await page.getByLabel('Nhập lại mật khẩu', { exact: true }).fill(value);
  await page.getByRole('button', { name: 'Lưu mật khẩu' }).click();
  await expect(page.getByRole('alert')).toContainText('Liên kết không hợp lệ hoặc đã hết hạn');
  await expect(verified).toHaveCount(0);
  await expect(page.getByRole('status')).toHaveCount(0);
});
