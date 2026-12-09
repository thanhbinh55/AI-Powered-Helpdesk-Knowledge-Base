import { expect, test } from '@playwright/test';
import { diffLines } from '../../src/features/knowledge/diffLines';
import { capture } from '../ticket/fixture';
import { documentFixture, knowledgeFixture } from './fixture';

test('compares a one-line version against nearly two million lines', () => {
  const diff = diffLines('Giữ lại' + '\nBỏ đi'.repeat(1_999_998), 'Giữ lại');
  expect(diff?.length).toBe(1_999_999);
});

test('large version comparisons show both full texts without a line diff', async ({ page }) => {
  const state = await knowledgeFixture(page, 'ADMIN', [documentFixture('article', { content: current })]);
  const lines = '\nDòng hướng dẫn'.repeat(2_000);
  const date = '2026-12-06T08:00:00Z';
  state.versions = [
    { versionNumber: 1, title: 'Bản đầu', content: 'Mở đầu cũ' + lines + '\nKết thúc cũ', createdAt: date },
    { versionNumber: 2, title: 'Bản sửa', content: 'Mở đầu mới' + lines + '\nKết thúc mới', createdAt: date },
  ];
  await page.getByRole('button', { name: 'Chính sách bảo hành tivi' }).click();
  await page.getByRole('tab', { name: 'Lịch sử phiên bản' }).click();
  await page.getByText('Phiên bản 2 · Bản sửa').click();
  await expect(page.getByText('Hai phiên bản quá dài để so sánh theo dòng.')).toBeVisible();
  await expect(page.locator('.kb-versions pre')).toHaveText(state.versions.map(version => version.content!));
  await expect(page.getByRole('list', { name: 'Thay đổi so với phiên bản trước' })).toHaveCount(0);
});

const earlier = 'Mở đầu\nThông tin chung\nĐiều kiện áp dụng\nGiữ hóa đơn giấy\n'
  + 'Chuẩn bị số sê-ri\nPhạm vi bảo hành\nLưu ý cho khách hàng\nLiên hệ cửa hàng cũ';
const current = 'Mở đầu\nThông tin chung\nĐiều kiện áp dụng\n**Dùng hóa đơn điện tử**\n'
  + 'Chuẩn bị số sê-ri\nPhạm vi bảo hành\nLưu ý cho khách hàng\nLiên hệ trung tâm hỗ trợ';

for (const width of [390, 1366]) {
  test(`version history shows changes, collapsed context, and full Markdown at ${width}px`, async ({ page }) => {
    await page.setViewportSize({ width, height: 900 });
    const state = await knowledgeFixture(page, 'ADMIN', [documentFixture('article', {
      content: current, published: true, viewCount: 38, helpfulCount: 12, notHelpfulCount: 2,
      category: 'TV', tags: ['HDMI', 'Âm thanh'],
    })]);
    const date = '2026-12-06T08:00:00Z';
    state.versions = [
      { versionNumber: 1, title: 'Bản đầu', content: earlier, createdAt: date },
      { versionNumber: 2, title: 'Bản chỉ có thông tin', content: null, createdAt: date },
      { versionNumber: 3, title: 'Cập nhật hóa đơn và liên hệ', content: current, createdAt: date },
      { versionNumber: 4, title: 'Cập nhật tiêu đề', content: current, createdAt: date },
    ];
    await expect(page.locator('.kb-ledger').getByText(/· 38 lượt xem/)).toBeVisible();
    await capture(page, 'qa-knowledge-ledger', width);
    await page.getByRole('button', { name: 'Chính sách bảo hành tivi' }).click();
    await expect(page.getByText('12 / 14 lượt')).toBeVisible();
    await capture(page, 'qa-knowledge-detail', width);

    await page.getByRole('tab', { name: 'Lịch sử phiên bản' }).click();
    const updated = page.locator('details').filter({ hasText: 'Phiên bản 3' });
    await updated.locator('summary').click();
    const diff = updated.getByRole('list', { name: 'Thay đổi so với phiên bản trước' });
    await expect(diff.locator('.kb-diff-added')).toContainText(['+', '+']);
    await expect(diff.locator('.kb-diff-added code')).toHaveText(['**Dùng hóa đơn điện tử**', 'Liên hệ trung tâm hỗ trợ']);
    await expect(diff.locator('.kb-diff-removed')).toContainText(['−', '−']);
    await expect(diff.locator('.kb-diff-removed code')).toHaveText(['Giữ hóa đơn giấy', 'Liên hệ cửa hàng cũ']);
    await expect(diff.locator('.kb-diff-same code')).toHaveText([
      'Thông tin chung', 'Điều kiện áp dụng', 'Chuẩn bị số sê-ri', 'Lưu ý cho khách hàng',
    ]);
    await expect(diff.getByLabel('Đã thu gọn các dòng không đổi')).toHaveCount(2);
    await diff.scrollIntoViewIfNeeded();
    await capture(page, 'qa-knowledge-versions-diff', width);
    await updated.getByRole('button', { name: 'Xem toàn văn' }).click();
    await expect(diff).toHaveCount(0);
    await expect(updated.locator('.kb-markdown strong')).toHaveText('Dùng hóa đơn điện tử');
    await capture(page, 'qa-knowledge-versions-full', width);
    await updated.getByRole('button', { name: 'Xem thay đổi' }).click();
    await expect(diff).toBeVisible();
    await updated.locator('summary').click();

    const equal = page.locator('details').filter({ hasText: 'Phiên bản 4' });
    await equal.locator('summary').click();
    await expect(equal.getByText('Nội dung giống phiên bản trước.')).toBeVisible();
    await capture(page, 'qa-knowledge-versions-equal', width);
  });
}
