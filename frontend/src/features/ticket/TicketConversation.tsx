import { Dispatch, SetStateAction, useEffect, useId, useRef, useState } from 'react';
import { createPortal } from 'react-dom';
import { AISuggestionCitationDto, MessageVisibility, TicketMessageDto, UserRole } from '../../types/api';
import { stripCitationMarks } from './citationMarks';
import { AISuggestionCard, CopilotView } from './components/AISuggestionCard';
import { CitationModal } from './components/CitationModal';
import { useCopilot } from './useCopilot';
import { formatTime } from './ticketView';

export function Thread({ messages, role, actorId }: { messages: TicketMessageDto[]; role: UserRole; actorId: string }) {
  const list = useRef<HTMLOListElement>(null);
  const atEnd = useRef(true);
  // The staff thread scrolls on its own: show the newest message, also when a growing reply box shrinks the thread.
  useEffect(() => {
    const thread = list.current;
    if (!thread) return;
    const toEnd = () => { thread.scrollTop = thread.scrollHeight; };
    // Do not pull someone reading older messages down when the other side replies.
    if (atEnd.current || messages[messages.length - 1]?.authorId === actorId) toEnd();
    const resize = new ResizeObserver(() => { if (atEnd.current) toEnd(); });
    resize.observe(thread);
    return () => resize.disconnect();
  }, [messages.length]);
  return <ol ref={list} className="tk-thread" aria-label="Hội thoại" onScroll={({ currentTarget: t }) => {
    atEnd.current = t.scrollHeight - t.scrollTop - t.clientHeight < 8;
  }}>{messages.map(m => {
    const own = m.authorId === actorId;
    const note = m.visibility === 'INTERNAL';
    const author = own ? 'Bạn' : m.authorName || (m.authorRole === 'CUSTOMER' ? 'Khách hàng' : 'Nhân viên hỗ trợ');
    if (note && role === 'CUSTOMER') return null;
    return <li key={m.id} className={[(own ? 'own' : ''), note ? 'note' : m.authorRole.toLowerCase()].join(' ')}>
      <small>{note && 'Ghi chú nội bộ · '}{author} · {formatTime(m.createdAt)}</small>
      <p>{m.body.trim()}</p>
    </li>;
  })}</ol>;
}

export type ReplyDraft = { PUBLIC: string; INTERNAL: string; suggestionId?: string };

type ComposerProps = {
  id: string; ticketNumber: string; staff: boolean; busy: boolean; readOnly: boolean;
  copilotSlot?: HTMLDivElement | null;
  draft: ReplyDraft; setDraft: Dispatch<SetStateAction<ReplyDraft>>;
  onSend: (body: string, visibility: MessageVisibility, suggestionId?: string) => Promise<boolean>;
};

export function Composer({ id, ticketNumber, staff, busy, readOnly, copilotSlot, draft, setDraft, onSend }: ComposerProps) {
  const [visibility, setVisibility] = useState<MessageVisibility>('PUBLIC');
  const [view, setView] = useState<CopilotView>(null);
  const [pendingDiscard, setPendingDiscard] = useState<{ id: string; step: 'confirm' | 'error' } | null>(null);
  const [citation, setCitation] = useState<AISuggestionCitationDto | null>(null);
  const [desktop, setDesktop] = useState(() => window.matchMedia('(min-width: 1280px)').matches);
  const textarea = useRef<HTMLTextAreaElement>(null);
  const trigger = useRef<HTMLButtonElement>(null);
  const panelId = useId();
  const copilot = useCopilot(id);
  const current = copilot.current;
  const internal = visibility === 'INTERNAL';
  const locked = busy || copilot.discarding;
  useEffect(() => {
    const media = window.matchMedia('(min-width: 1280px)');
    const resize = () => setDesktop(media.matches);
    media.addEventListener('change', resize);
    return () => media.removeEventListener('change', resize);
  }, []);

  function closePanel(focusComposer = false) {
    setPendingDiscard(null);
    setView(null);
    requestAnimationFrame(() => (focusComposer ? textarea : trigger).current?.focus());
  }

  function insert() {
    if (current?.status !== 'GENERATED' || !current.suggestedText) return;
    const text = stripCitationMarks(current.suggestedText, current.citations);
    if (draft.PUBLIC.trim() && draft.PUBLIC !== text &&
        !window.confirm('Thay nội dung đang soạn bằng gợi ý AI?')) return;
    setDraft(previous => ({ ...previous, PUBLIC: text, suggestionId: current.id }));
    closePanel(true);
  }

  function detach(suggestionId: string) {
    setDraft(previous => previous.suggestionId === suggestionId
      ? { ...previous, suggestionId: undefined } : previous);
  }

  async function discard() {
    if (!pendingDiscard || locked || readOnly) return;
    const target = pendingDiscard.id;
    if (await copilot.discard(target)) {
      detach(target);
      setPendingDiscard(null);
    } else {
      setPendingDiscard({ id: target, step: 'error' });
    }
  }

  return <section className={'tk-composer ' + (internal ? 'internal' : readOnly ? 'read-only' : '')}>
    {staff ? <div className="tk-actions">
      {!readOnly && <>
        <button disabled={locked} aria-pressed={!internal} onClick={() => setVisibility('PUBLIC')}>Trả lời khách hàng</button>
        <button disabled={locked} aria-pressed={internal} onClick={() => { setVisibility('INTERNAL'); setView(null); setPendingDiscard(null); }}>Ghi chú nội bộ</button>
      </>}
      {!internal && <button className="tk-ai-trigger" ref={trigger} disabled={locked} aria-controls={panelId} aria-expanded={!!view}
        onClick={() => { if (view) closePanel(); else { setView(readOnly ? 'history' : 'suggestion'); void copilot.loadHistory(); } }}>
        {readOnly ? 'Lịch sử gợi ý AI' : 'Trợ lý AI'}</button>}
    </div> : <h3>Trả lời nhân viên hỗ trợ</h3>}
    {staff && !internal && copilotSlot && createPortal(<>
      <AISuggestionCard id={panelId} ticketNumber={ticketNumber} isDesktop={desktop} view={view}
        current={current} history={copilot.history} historyStatus={copilot.historyStatus}
        isGenerating={copilot.isGenerating} generateError={copilot.generateError} discarding={copilot.discarding}
        canGenerate={!readOnly && !busy} discardStep={pendingDiscard?.step ?? null} onClose={() => closePanel()}
        onToggleHistory={() => {
          setPendingDiscard(null);
          if (view === 'history') setView('suggestion');
          else { setView('history'); void copilot.loadHistory(); }
        }}
        onReloadHistory={copilot.loadHistory} onSelect={key => { copilot.select(key); setPendingDiscard(null); setView('suggestion'); }}
        onGenerate={copilot.generate} onInsert={insert}
        onDiscard={() => { if (current) setPendingDiscard({ id: current.id, step: 'confirm' }); }}
        onConfirmDiscard={discard} onCancelDiscard={() => setPendingDiscard(null)}
        onContinueManually={() => { setDraft(previous => ({ ...previous, suggestionId: undefined })); closePanel(true); }}
        onViewCitation={setCitation} />
      <CitationModal citation={citation} onClose={() => setCitation(null)} />
    </>, copilotSlot)}
    {!readOnly && <form onSubmit={async e => {
      e.preventDefault();
      if (locked || !draft[visibility].trim()) return;
      const source = internal ? undefined : draft.suggestionId;
      if (await onSend(draft[visibility], visibility, source)) {
        setDraft(previous => internal ? { ...previous, INTERNAL: '' } : { ...previous, PUBLIC: '', suggestionId: undefined });
      }
    }}>
      <textarea ref={textarea} aria-label={internal ? 'Nội dung ghi chú nội bộ' : 'Nội dung phản hồi'} required maxLength={5000}
        disabled={locked} value={draft[visibility]} placeholder={internal ? 'Nhập ghi chú cho nhóm xử lý…' : 'Nhập phản hồi…'}
        onChange={e => {
          const value = e.target.value;
          setDraft(previous => ({ ...previous, [visibility]: value, suggestionId: internal || value.trim() ? previous.suggestionId : undefined }));
        }} />
      <footer><small>{internal ? 'Chỉ nhân viên phụ trách và quản trị viên xem được.' : staff ? 'Khách hàng xem được tin nhắn này.' : `Tin nhắn được lưu vào phiếu ${ticketNumber}.`}</small>
        <button className="tk-primary" disabled={locked || !draft[visibility].trim()}>{internal ? 'Lưu ghi chú' : 'Gửi phản hồi'}</button>
      </footer>
    </form>}
  </section>;
}
