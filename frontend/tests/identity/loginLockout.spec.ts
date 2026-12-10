import { expect, test } from '@playwright/test';
import { formatClock } from '../../src/lib/formatTime';
import { capture } from '../ticket/fixture';

const lockMessage = 'Tài khoản tạm thời bị khóa do nhập sai mật khẩu 5 lần. Vui lòng thử lại sau.';

for (const width of [390, 1366]) {
  for (const state of ['future', 'missing', 'invalid', 'past'] as const) {
    test(`login lockout shows the ${state} unlock time at ${width}px`, async ({ page }) => {
      await page.setViewportSize({ width, height: 844 });
      const lockedUntil = state === 'future' ? new Date(Date.now() + 6.5 * 60_000).toISOString()
        : state === 'past' ? new Date(Date.now() - 30_000).toISOString()
          : state === 'invalid' ? 'invalid-date' : undefined;
      await page.route('**/api/v1/auth/refresh', route => route.fulfill({ status: 401, json: {} }));
      let attempts = 0;
      const lockAttempt = state === 'future' ? 5 : 1;
      let release = () => {};
      const reply = new Promise<void>(resolve => { release = resolve; });
      await page.route('**/api/v1/auth/login', async route => {
        attempts++;
        if (state === 'future' && attempts === lockAttempt) await reply;
        return attempts === lockAttempt
          ? route.fulfill({ status: 423, json: { error: { code: 'ACCOUNT_LOCKED', message: lockMessage, details: { lockedUntil } } } })
          : route.fulfill({ status: 401, json: { error: { code: 'UNAUTHORIZED' } } });
      });
      await page.goto('/');
      await page.getByLabel('Email', { exact: true }).fill('customer@example.test');
      await page.getByLabel('Mật khẩu', { exact: true }).fill('incorrect');
      const submit = page.getByRole('button', { name: 'Đăng nhập', exact: true });
      const alert = page.getByRole('alert');
      for (let attempt = 1; attempt < lockAttempt; attempt++) {
        await submit.click();
        await expect(alert).toHaveText('Email hoặc mật khẩu không chính xác.');
      }
      await submit.click();
      if (state === 'future') {
        await expect(page.getByRole('button', { name: 'Đang xử lý…', exact: true })).toBeDisabled();
        release();
      }
      await expect(alert).toContainText('Tài khoản đang tạm khóa');
      await expect(alert).toContainText(lockMessage);
      await expect(alert).toContainText(state === 'future' ? `Mở khóa lúc ${formatClock(lockedUntil!)} (còn 7 phút).`
        : state === 'past' ? 'Bạn có thể thử đăng nhập lại ngay.' : 'Vui lòng thử lại sau ít phút.');
      await capture(page, `login-lockout-${state}`, width);

      if (state === 'future') {
        await page.getByLabel('Email', { exact: true }).fill('other@example.test');
        await expect(alert).toHaveCount(0);
      } else if (state === 'missing') {
        await submit.click();
        await expect(alert).toContainText('Email hoặc mật khẩu không chính xác.');
      }
    });
  }
}
