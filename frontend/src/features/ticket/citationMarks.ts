import type { AISuggestionCitationDto } from '../../types/api';

export function stripCitationMarks(text: string, citations: readonly Pick<AISuggestionCitationDto, 'citationOrder'>[]) {
  if (citations.length === 0) return text;

  const orders = citations.map(({ citationOrder }) => citationOrder).join('|');
  // The backend accepts up to three digits, including leading zeroes.
  const mark = `\\[(?=\\d{1,3}\\])0*(?:${orders})\\]`;
  const space = '[^\\S\\r\\n\\u2028\\u2029]*';
  const marks = new RegExp(`(${space})${mark}(?:${space}(?:,${space})?${mark})*(${space})`, 'g');
  const lineBreak = /[\r\n\u2028\u2029]/;

  return text.replace(marks, (match, before: string, after: string, offset: number) => {
    const previous = text.charAt(offset - 1);
    const next = text.charAt(offset + match.length);
    if (!next || lineBreak.test(next) || /[.,!?;:…)\]]/.test(next)) return '';
    return previous && !lineBreak.test(previous) ? before || after : before;
  });
}
