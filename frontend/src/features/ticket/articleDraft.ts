import type { ArticleDraft, TicketDto, TicketMessageDto, TicketSummaryDto } from '../../types/api';

export function buildArticleDraft(ticket: TicketDto, messages: TicketMessageDto[], summary?: TicketSummaryDto): ArticleDraft {
  const singleLine = (text: string) => text.replace(/\s+/g, ' ').trim();
  const privateText = [...messages.map(message => message.body), ticket.ticketNumber,
    ticket.requesterName, ticket.assignedAgentName, ticket.recommendedAgentName, ...messages.map(message => message.authorName)];
  const redact = (text: string) => {
    let result = singleLine(text);
    for (const value of privateText) {
      const literal = value && singleLine(value).replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
      if (literal) result = result.replace(new RegExp(`(?<![\\p{L}\\p{N}])${literal}(?![\\p{L}\\p{N}])`, 'giu'), '');
    }
    // shortcut: matches known names and common contact formats, add server-side redaction for other personal data.
    return result
      .replace(/[\w.+-]+@[\w.-]+\.[a-z]{2,}/gi, '')
      .replace(/(?<!\d)(?:\+?\d[\d ().-]{7,}\d)(?!\d)/g, '')
      .replace(/(?<![\p{L}\p{N}])HD-\d+/giu, '')
      .trim()
      .replace(/[\\`*_{}\[\]()<>#!|]/g, '\\$&')
      .replace(/^([-+=~])|^(\d+)([.)])/g, (_, marker, number, delimiter) =>
        marker ? `\\${marker}` : `${number}\\${delimiter}`);
  };
  const issue = redact(summary?.summary ?? '') || redact(ticket.subject);
  const steps = summary?.keyPoints?.map(redact).filter(Boolean).map(point => `- ${point}`).join('\n');
  return { title: ticket.subject, content: [
    '## Vấn đề', issue, '## Cách xử lý', steps, '## Khi nào cần tạo yêu cầu hỗ trợ',
  ].filter(Boolean).join('\n\n') };
}
