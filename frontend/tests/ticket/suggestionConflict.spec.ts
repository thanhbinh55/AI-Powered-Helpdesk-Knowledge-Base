import { expect, test } from '@playwright/test';
import type { AISuggestionDto, TicketDto, TicketMessageDto } from '../../src/types/api';

test('keeps an edited AI draft and reloads the conversation after a version conflict', async ({ page }) => {
  const createdAt = '2026-12-06T08:00:00Z';
  const user = { id: 'agent', role: 'AGENT', email: 'agent@example.test', enabled: true,
    fullName: 'Nhân viên kiểm thử', createdAt };
  const ticket: TicketDto = { id: 'ticket', ticketNumber: 'TK-123', subject: 'Tivi không lên nguồn',
    status: 'IN_PROGRESS', priority: 'NORMAL', version: 0, requesterId: 'customer',
    assignedAgentId: user.id, createdAt, updatedAt: createdAt };
  const suggestion: AISuggestionDto = { id: 'suggestion', ticketId: ticket.id, requestedBy: user.id,
    status: 'GENERATED', suggestedText: 'Vui lòng kiểm tra nguồn điện.', citations: [{
      chunkId: 'warranty', citationOrder: 1, documentTitle: 'Hướng dẫn của hãng', excerpt: 'Kiểm tra nguồn điện.',
    }],
    promptVersion: 'electronics-v4', createdAt };
  const latest: TicketMessageDto = { id: 'customer-message', ticketId: ticket.id, authorId: 'customer',
    authorRole: 'CUSTOMER', visibility: 'PUBLIC', body: 'Tôi đã thử một ổ điện khác.', createdAt };
  const edited = 'Tôi đã sửa bản nháp này.';
  let generated = false;
  let conflicted = false;

  await page.route('**/api/v1/**', async route => {
    const request = route.request();
    const url = new URL(request.url());
    const method = request.method();
    const path = url.pathname;
    if (path === '/api/v1/auth/refresh') return route.fulfill({
      json: { data: { user, accessToken: 'fixture-only', expiresInSeconds: 900 } },
    });
    if (path === '/api/v1/users/me') return route.fulfill({ json: { data: user } });
    if (path === '/api/v1/tickets/cursor') {
      const data = url.searchParams.get('assignedTo') === 'me' ? [ticket] : [];
      return route.fulfill({ json: { data, page: { size: 12, hasNext: false, nextCursor: null, totalElements: data.length } } });
    }
    if (path === '/api/v1/tickets') {
      const data = url.searchParams.get('assignedTo') === 'me' ? [ticket] : [];
      return route.fulfill({ json: { data, page: { number: 0, size: 20, totalElements: data.length, totalPages: 1 } } });
    }
    if (path === '/api/v1/tickets/ticket') return route.fulfill({ json: { data: ticket } });
    if (path.endsWith('/events')) return route.fulfill({ json: { data: [] } });
    if (path.endsWith('/ai-suggestions/suggestion/sources/warranty/origin')) {
      return route.fulfill({ json: { data: 'https://example.com/tv-support' } });
    }
    if (path.endsWith('/ai-suggestions')) {
      if (method === 'POST') {
        generated = true;
        return route.fulfill({ status: 201, json: { data: suggestion } });
      }
      return route.fulfill({ json: { data: generated ? [suggestion] : [] } });
    }
    if (path.endsWith('/messages')) {
      if (method === 'GET') return route.fulfill({ json: { data: conflicted ? [latest] : [] } });
      const sent = request.postDataJSON();
      if (conflicted) {
        expect(sent).toEqual({ body: edited, visibility: 'PUBLIC' });
        return route.fulfill({ status: 201, json: { data: {} } });
      }
      expect(sent).toEqual({ body: edited, visibility: 'PUBLIC', suggestionId: suggestion.id });
      conflicted = true;
      ticket.version++;
      return route.fulfill({
        status: 409, json: { error: { code: 'TICKET_VERSION_CONFLICT', message: 'Phiếu đã thay đổi.' } },
      });
    }
    return route.fulfill({ status: 404 });
  });

  await page.goto('/');
  await page.getByRole('button', { name: 'Phiếu của tôi' }).click();
  await page.getByRole('button', { name: /Tivi không lên nguồn/ }).click();
  await page.getByRole('button', { name: 'Tạo gợi ý trả lời' }).click();
  await page.getByRole('button', { name: /Hướng dẫn của hãng/ }).click();
  const citation = page.getByRole('dialog', { name: 'Nguồn [1]' });
  await expect(citation.getByRole('link', { name: 'Mở nguồn gốc' })).toHaveAttribute('href', 'https://example.com/tv-support');
  await citation.getByRole('button', { name: 'Đóng nguồn trích dẫn' }).click();
  await page.getByRole('button', { name: 'Chèn vào phản hồi' }).click();
  const draft = page.getByRole('textbox', { name: 'Nội dung phản hồi' });
  await expect(draft).toHaveValue(suggestion.suggestedText!);
  await draft.fill(edited);
  await page.getByRole('button', { name: 'Gửi phản hồi' }).click();

  await expect(page.getByRole('alert')).toHaveText('Phiếu vừa thay đổi. Vui lòng xem lại bản nháp trước khi gửi.');
  await expect(page.getByText(latest.body)).toBeVisible();
  await expect(draft).toHaveValue(edited);
  await expect(page.getByRole('button', { name: 'Gửi phản hồi' })).toBeDisabled();
  await page.getByRole('button', { name: 'Tiếp tục soạn thủ công' }).click();
  await expect(draft).toBeFocused();
  await expect(draft).toHaveValue(edited);
  await page.getByRole('button', { name: 'Gửi phản hồi' }).click();
  await expect(draft).toHaveValue('');
});
