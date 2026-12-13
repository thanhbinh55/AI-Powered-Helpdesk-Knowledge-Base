import { expect, test } from '@playwright/test';
import { payload, ticketRoutes } from './fixture';

test('a short Q&A title prefill focuses the field that needs correction', async ({ page }) => {
  const fixture = await ticketRoutes(page, 'CUSTOMER', []);
  const article = { documentId: 'hdmi', title: 'Hướng dẫn kiểm tra cáp HDMI', excerpt: 'Kiểm tra kết nối.' };
  fixture.handle = async (route, url) => {
    if (url.pathname.endsWith('/public-search/cursor')) {
      await route.fulfill({ json: { data: [article], page: { size: 10, hasNext: false, nextCursor: null, totalElements: 1 } } });
    }
    else if (url.pathname.endsWith('/documents/hdmi')) await payload(route, { ...article, content: article.excerpt });
    else return false;
    return true;
  };
  await page.goto('/');
  await page.getByRole('button', { name: 'Hỏi đáp', exact: true }).click();
  await page.getByRole('searchbox', { name: 'Tìm bài viết' }).fill('HDMI');
  await page.getByRole('button', { name: 'Tìm kiếm' }).click();
  await page.getByRole('button', { name: article.title }).click();
  await page.getByRole('button', { name: 'Tạo yêu cầu hỗ trợ' }).click();
  const title = page.getByRole('textbox', { name: 'Tiêu đề', exact: true });
  await expect(title).toHaveValue('HDMI');
  await expect(title).toBeFocused();
  await expect(title).toHaveAccessibleDescription('Tiêu đề cần ít nhất 5 ký tự. Hãy bổ sung mô tả ngắn cho yêu cầu.');
  await title.fill('TV không nhận cổng HDMI');
  await page.getByRole('textbox', { name: 'Mô tả vấn đề' }).fill('TV không nhận cáp HDMI đang kết nối.');
  await expect(page.getByRole('button', { name: 'Gửi yêu cầu' })).toBeEnabled();
});
