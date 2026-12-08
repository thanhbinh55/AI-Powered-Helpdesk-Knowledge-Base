import { expect, test } from '@playwright/test';
import { stripCitationMarks } from '../../src/features/ticket/citationMarks';

test('removes only cited marks and keeps the reply formatting', () => {
  const text = 'Lỗi sản xuất [1].\nCó bảo hành [1][2] theo chính sách [01], [2]!\r\n[2] Xem mục [2024], [5] và [0001].';
  const citations = [{ citationOrder: 1 }, { citationOrder: 2 }];

  expect(stripCitationMarks(text, citations)).toBe(
    'Lỗi sản xuất.\nCó bảo hành theo chính sách!\r\nXem mục [2024], [5] và [0001].',
  );
  expect(stripCitationMarks(text, [])).toBe(text);
});
