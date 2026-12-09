import type { ArticleDraft, TicketDto, TicketMessageDto, TicketSummaryDto } from '../../types/api';

/** Starts an article from the AI summary. Messages are never copied; an admin rewrites the text before saving it. */
export function buildArticleDraft(ticket: TicketDto, messages: TicketMessageDto[], summary?: TicketSummaryDto): ArticleDraft {
  const known = [ticket.ticketNumber, ticket.requesterName, ticket.assignedAgentName, ...messages.map(message => message.authorName)]
    .filter((value): value is string => !!value?.trim())
    .map(value => new RegExp(`(?<![\\p{L}\\p{N}])${value.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}(?![\\p{L}\\p{N}])`, 'giu'));
  // shortcut: removes known names and common contact formats only, add server-side redaction for other personal data.
  const clean = (text: string) => known.reduce((result, value) => result.replace(value, ''), text)
    .replace(/[\w.+-]+@[\w.-]+\.[a-z]{2,}/gi, '')
    .replace(/(?<!\d)(?:\+84|0)(?:[ ().-]*\d){9,10}(?!\d)/g, '')
    .replace(/<[^<>]*>/gu, ' ')
    .replace(/!?\[([^\[\]]*)\]\([^()]*\)/gu, '$1')
    .replace(/(?:\b[a-z][a-z0-9+.-]*:\/\/|\bwww\.)\S+/giu, ' ')
    .replace(/[<>\[\]\\]/gu, ' ')
    .replace(/(?<![\p{L}\p{N}])(?:\d(?:[ -]?\d){12,18}|\d{12}|\d{9})(?![\p{L}\p{N}])/gu, '')
    .replace(/\s+/g, ' ').trim();
  const steps = summary?.keyPoints?.map(clean).filter(Boolean).map(point => `- ${point}`).join('\n');
  const title = clean(ticket.subject);
  return { title, content: [
    '## Vấn đề', clean(summary?.summary ?? '') || title, '## Cách xử lý', steps, '## Khi nào cần tạo yêu cầu hỗ trợ',
  ].filter(Boolean).join('\n\n') };
}
