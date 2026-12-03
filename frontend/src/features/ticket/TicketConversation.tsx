import { useState } from 'react';
import { aiWorkflowApi } from '../../services/aiWorkflowApi';
import { AISuggestionDto, MessageVisibility, TicketMessageDto, UserRole } from '../../types/api';
import { errorText, formatTime } from './ticketView';

export function Thread({ messages, role, actorId }: { messages: TicketMessageDto[]; role: UserRole; actorId: string }) {
  return <ol className="tk-thread" aria-label="Hội thoại">{messages.map(m => {
    const own = m.authorId === actorId;
    const note = m.visibility === 'INTERNAL';
    const author = own ? 'Bạn' : m.authorName || (m.authorRole === 'CUSTOMER' ? 'Khách hàng' : 'Nhân viên hỗ trợ');
    if (note && role === 'CUSTOMER') return null;
    return <li key={m.id} className={[(own ? 'own' : ''), note ? 'note' : m.authorRole.toLowerCase()].join(' ')}>
      <small>{note && 'Ghi chú nội bộ · '}{author} · {formatTime(m.createdAt)}</small>
      <p>{m.body}</p>
    </li>;
  })}</ol>;
}

type ComposerProps = {
  id: string; staff: boolean; busy: boolean;
  onSend: (body: string, visibility: MessageVisibility, suggestionId?: string) => Promise<boolean>;
};
export function Composer({ id, staff, busy, onSend }: ComposerProps) {
  const [visibility, setVisibility] = useState<MessageVisibility>('PUBLIC');
  const [draft, setDraft] = useState({ PUBLIC: '', INTERNAL: '' });
  const [copilot, setCopilot] = useState(false);
  const [generating, setGenerating] = useState(false);
  const [suggestion, setSuggestion] = useState<AISuggestionDto>();
  const [source, setSource] = useState<string>();
  const [error, setError] = useState('');
  async function generate() {
    setGenerating(true);
    setError('');
    try { setSuggestion(await aiWorkflowApi.generateSuggestion(id)); }
    catch (e) { setError(errorText(e)); }
    finally { setGenerating(false); }
  }
  const internal = visibility === 'INTERNAL';
  return <section className={'tk-composer ' + (internal ? 'internal' : '')}>
    {staff ? <div className="tk-actions">
      <button disabled={busy} aria-pressed={!internal} onClick={() => setVisibility('PUBLIC')}>Trả lời khách hàng</button>
      <button disabled={busy} aria-pressed={internal} onClick={() => setVisibility('INTERNAL')}>Ghi chú nội bộ</button>
      {!internal && <button onClick={() => setCopilot(!copilot)} aria-expanded={copilot}>Trợ lý AI</button>}
    </div> : <h3>Trả lời nhân viên hỗ trợ</h3>}
    {staff && copilot && !internal && <aside className="tk-copilot">
      <h3>Gợi ý trả lời</h3>
      {error && <p role="alert">{error}</p>}
      {suggestion?.suggestedText && <><p>{suggestion.suggestedText}</p>
        {suggestion.citations.map(c => <details key={c.citationOrder}>
          <summary>{c.documentTitle}{c.pageNumber != null && ' · Trang ' + c.pageNumber}</summary>
          <p>{c.excerpt}</p></details>)}
        <button disabled={busy || generating} onClick={() => {
          setDraft(previous => ({ ...previous, PUBLIC: suggestion.suggestedText || '' }));
          setSource(suggestion.id);
        }}>Dùng bản nháp</button></>}
      {suggestion?.status === 'INSUFFICIENT_EVIDENCE' && <p>Chưa đủ căn cứ để gợi ý trả lời.</p>}
      <button disabled={generating || busy} onClick={generate}>{generating ? 'Đang tạo gợi ý…' : 'Tạo gợi ý trả lời'}</button>
    </aside>}
    <form onSubmit={async e => {
      e.preventDefault();
      if (await onSend(draft[visibility], visibility, internal ? undefined : source)) {
        setDraft(previous => ({ ...previous, [visibility]: '' }));
        if (!internal) { setSource(undefined); setSuggestion(undefined); }
      }
    }}>
      <textarea aria-label={internal ? 'Nội dung ghi chú nội bộ' : 'Nội dung phản hồi'} required maxLength={5000}
        disabled={busy} value={draft[visibility]} placeholder={internal ? 'Nhập ghi chú cho nhóm xử lý…' : 'Nhập phản hồi…'}
        onChange={e => setDraft({ ...draft, [visibility]: e.target.value })} />
      <footer><small>{internal ? 'Chỉ nhân viên phụ trách và quản trị viên xem được.' : 'Tin nhắn công khai trong phiếu.'}</small>
        <button className="tk-primary" disabled={busy || !draft[visibility].trim()}>{internal ? 'Lưu ghi chú' : 'Gửi phản hồi'}</button>
      </footer>
    </form>
  </section>;
}
