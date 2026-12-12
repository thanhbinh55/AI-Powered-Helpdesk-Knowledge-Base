import { expect, test, type Page } from '@playwright/test';
import type { AISuggestionDto, AISuggestionStatus } from '../../src/types/api';
import { capture, fail, openLedger, payload, ticketFixture, ticketRoutes } from './fixture';

async function openSuggestion(page: Page, status: AISuggestionStatus, role: 'AGENT' | 'ADMIN' = 'AGENT',
                              closed = false) {
  const ticket = ticketFixture('1', { status: closed ? 'CLOSED' : 'IN_PROGRESS', assignedAgentId: 'agent' });
  const suggestion: AISuggestionDto = {
    id: 'suggestion', ticketId: ticket.id, requestedBy: 'previous', requesterName: 'Nhân viên trước',
    status, suggestedText: ['FAILED', 'INSUFFICIENT_EVIDENCE'].includes(status) ? null : 'Kiểm tra cáp HDMI.',
    promptVersion: 'test', createdAt: ticket.createdAt, citations: [], myFeedback: null,
  };
  const state = await ticketRoutes(page, role, [ticket]);
  const response = { delay: Promise.resolve(), error: false };
  state.handle = async (route, url) => {
    const path = '/api/v1/tickets/1/ai-suggestions';
    if (url.pathname === path) await payload(route, [suggestion]);
    else if (url.pathname === path + '/suggestion/feedback' && route.request().method() === 'PUT') {
      await response.delay;
      if (response.error) await fail(route, 500, 'INTERNAL_SERVER_ERROR');
      else {
        suggestion.myFeedback = route.request().postDataJSON().rating;
        await payload(route, { suggestionId: suggestion.id, rating: suggestion.myFeedback,
          createdAt: ticket.createdAt, updatedAt: ticket.updatedAt });
      }
    } else return false;
    return true;
  };
  if (role === 'ADMIN') await openLedger(page);
  else {
    await page.goto('/');
    const menu = page.getByRole('button', { name: 'Mở menu', exact: true });
    const mine = page.getByRole('button', { name: 'Phiếu của tôi', exact: true });
    await expect(menu.or(mine).first()).toBeVisible();
    if (await menu.isVisible()) await menu.click();
    await mine.click();
  }
  await page.locator('.tk-row').filter({ hasText: ticket.ticketNumber }).click();
  const assistant = page.getByRole('dialog', { name: 'Trợ lý AI', exact: true });
  const history = page.getByRole('dialog', { name: 'Lịch sử gợi ý AI' });
  if (closed) {
    await page.getByRole('button', { name: 'Lịch sử gợi ý AI' }).click();
    await history.getByRole('button', { name: /Đã sử dụng/ }).click();
  } else {
    const trigger = page.getByRole('button', { name: 'Trợ lý AI', exact: true });
    await expect(trigger).toBeVisible();
    if (await trigger.getAttribute('aria-expanded') === 'false') await trigger.click();
  }
  await expect(assistant.getByText(/Người yêu cầu: Nhân viên trước/)).toBeVisible();
  const helpful = assistant.getByRole('button', { name: 'Hữu ích', exact: true });
  const unhelpful = assistant.getByRole('button', { name: 'Không hữu ích', exact: true });
  return { assistant, history, helpful, unhelpful, response };
}

for (const width of [1366, 390]) {
  test(`assigned agent saves and changes feedback at ${width}px`, async ({ page }) => {
    await page.setViewportSize({ width, height: 844 });
    const { assistant, history, helpful, unhelpful, response } = await openSuggestion(page, 'GENERATED');
    await expect(helpful).toHaveAttribute('aria-pressed', 'false');
    await expect(unhelpful).toHaveAttribute('aria-pressed', 'false');
    let release!: () => void;
    response.delay = new Promise<void>(resolve => { release = resolve; });
    await helpful.click();
    try {
      await expect(assistant.getByRole('status')).toHaveText('Đang lưu đánh giá…');
      await expect(helpful).toBeDisabled();
      await expect(unhelpful).toBeDisabled();
      await expect(helpful).toHaveAttribute('aria-pressed', 'false');
    } finally {
      release();
    }
    await expect(assistant.getByRole('status')).toHaveText('Đã lưu đánh giá');
    await expect(helpful).toHaveAttribute('aria-pressed', 'true');
    await unhelpful.click();
    await expect(unhelpful).toHaveAttribute('aria-pressed', 'true');
    await expect(helpful).toHaveAttribute('aria-pressed', 'false');
    await assistant.getByRole('button', { name: /Lịch sử/ }).click();
    await expect(history.getByText('Đã đánh giá: Không hữu ích')).toBeVisible();
    await history.getByRole('listitem').getByRole('button').click();
    await expect(unhelpful).toHaveAttribute('aria-pressed', 'true');
    await capture(page, 'feedback-generated', width);
  });

  test(`closed ticket allows feedback on applied suggestions at ${width}px`, async ({ page }) => {
    await page.setViewportSize({ width, height: 844 });
    const { assistant, helpful, unhelpful } = await openSuggestion(page, 'APPLIED', 'AGENT', true);
    await helpful.click();
    await expect(helpful).toHaveAttribute('aria-pressed', 'true');
    await expect(assistant.getByRole('button', { name: 'Tạo lại' })).toHaveCount(0);
    for (const button of [helpful, unhelpful]) {
      expect(await button.evaluate(el => el.getBoundingClientRect().height)).toBeGreaterThanOrEqual(44);
    }
    expect(await assistant.evaluate(el => el.scrollWidth <= el.clientWidth)).toBe(true);
    await capture(page, 'feedback-closed', width);
  });
}

test('save failure preserves the last confirmed choice and permits retry', async ({ page }) => {
  const { assistant, helpful, unhelpful, response } = await openSuggestion(page, 'GENERATED');
  await helpful.click();
  await expect(helpful).toHaveAttribute('aria-pressed', 'true');
  response.error = true;
  await unhelpful.click();
  await expect(assistant.getByRole('alert')).toContainText('Chưa lưu được đánh giá');
  await expect(helpful).toHaveAttribute('aria-pressed', 'true');
  await expect(unhelpful).toHaveAttribute('aria-pressed', 'false');
  response.error = false;
  await unhelpful.click();
  await expect(unhelpful).toHaveAttribute('aria-pressed', 'true');
  await expect(assistant.getByRole('alert')).toHaveCount(0);
});

for (const status of ['FAILED', 'INSUFFICIENT_EVIDENCE', 'DISCARDED'] as const) {
  test(`${status} hides rating controls`, async ({ page }) => {
    const { helpful, unhelpful } = await openSuggestion(page, status);
    await expect(helpful.or(unhelpful)).toHaveCount(0);
  });
}

test('admin cannot rate a suggestion from detail or history', async ({ page }) => {
  const { assistant, history, helpful, unhelpful } = await openSuggestion(page, 'GENERATED', 'ADMIN');
  await expect(helpful.or(unhelpful)).toHaveCount(0);
  await assistant.getByRole('button', { name: /Lịch sử/ }).click();
  await expect(history.getByRole('listitem')).toBeVisible();
  await expect(history.getByRole('button', { name: /hữu ích/i })).toHaveCount(0);
  await history.getByRole('listitem').getByRole('button').click();
  await expect(assistant).toBeVisible();
  await expect(helpful.or(unhelpful)).toHaveCount(0);
});
