import { Fragment, useEffect, useId, useRef, useState } from 'react';
import { createPortal } from 'react-dom';
import { vietnameseValidation } from '../../lib/vietnameseValidation';
import { AISuggestionCitationDto, MessageVisibility, TicketEventDto, TicketMessageDto, TicketStatusChange, UserRole } from '../../types/api';
import { stripCitationMarks } from './citationMarks';
import { AISuggestionCard, CopilotView } from './components/AISuggestionCard';
import { CitationModal } from './components/CitationModal';
import { useCopilot, type useTicketSummary } from './useCopilot';
import { formatClock, formatDay } from '../../lib/formatTime';
import { StatusStamp } from './TicketList';
import { eventStatus, priorityChange } from './ticketView';
import { useReplyDraft } from './replyDrafts';

function eventText(event: TicketEventDto, actorId: string) {
  const actor = event.actorId === actorId ? 'Bạn' : event.actorName || 'Hệ thống';
  const agent = typeof event.newValue === 'object' && event.newValue?.assignedAgentName;
  if (event.eventType === 'CLAIMED') return `${actor} nhận xử lý phiếu`;
  if (event.eventType === 'PRIORITY_CHANGED') return `${actor} đổi mức ưu tiên · ${priorityChange(event)}`;
  if (event.eventType === 'STATUS_CHANGED') {
    const reopened = typeof event.oldValue === 'object' && event.oldValue?.status === 'RESOLVED';
    return actor + {
      OPEN: ' chuyển về phiếu mới', IN_PROGRESS: reopened ? ' mở lại phiếu' : ' đã trả lời, phiếu được xử lý tiếp',
      WAITING_CUSTOMER: ' yêu cầu thêm thông tin', RESOLVED: ' đánh dấu đã giải quyết', CLOSED: ' đóng phiếu',
    }[eventStatus(event) ?? 'OPEN'];
  }
  return `${actor} giao phiếu cho ${agent || 'nhân viên khác'}`;
}

type ThreadProps = { messages: TicketMessageDto[]; events: (TicketEventDto | TicketStatusChange)[]; role: UserRole; actorId: string };

export function Thread({ messages, events, role, actorId }: ThreadProps) {
  const list = useRef<HTMLOListElement>(null);
  const atEnd = useRef(true);
  const entries = [
    ...messages.filter(m => role !== 'CUSTOMER' || m.visibility !== 'INTERNAL').map(message => ({ at: message.createdAt, message, event: undefined })),
    ...events.filter(e => 'status' in e || ['CLAIMED', 'ASSIGNED', 'REASSIGNED', 'STATUS_CHANGED', 'PRIORITY_CHANGED'].includes(e.eventType))
      .map(event => ({ at: event.createdAt, event, message: undefined })),
  ].sort((a, b) => Date.parse(a.at) - Date.parse(b.at));
  const newest = entries[entries.length - 1];
  const newestAuthor = newest?.message?.authorId ?? (newest?.event && 'actorId' in newest.event ? newest.event.actorId : undefined);
  // The staff thread scrolls on its own: show the newest message, also when a growing reply box shrinks the thread.
  useEffect(() => {
    const thread = list.current;
    if (!thread) return;
    const toEnd = () => { thread.scrollTop = thread.scrollHeight; };
    // Do not pull someone reading older messages down when the other side replies.
    if (atEnd.current || newestAuthor === actorId) toEnd();
    const resize = new ResizeObserver(() => { if (atEnd.current) toEnd(); });
    resize.observe(thread);
    return () => resize.disconnect();
  }, [entries.length, newestAuthor, actorId]);
  return <ol ref={list} className="tk-thread" aria-label="Hội thoại" onScroll={({ currentTarget: t }) => {
    atEnd.current = t.scrollHeight - t.scrollTop - t.clientHeight < 8;
  }}>{entries.map(({ at, message: m, event }, index) => {
    const previous = entries[index - 1];
    const newDay = !previous || formatDay(previous.at) !== formatDay(at);
    const day = newDay && <li className="tk-day tk-kicker">{formatDay(at)}</li>;
    if (event) {
      const status = 'status' in event ? event.status : event.eventType === 'REASSIGNED' ? undefined : eventStatus(event);
      return <Fragment key={event.id}>{day}<li className="tk-event">
        {status && <StatusStamp status={status} customer={role === 'CUSTOMER'} />}
        <small><time dateTime={at}>{formatClock(at)}</time>{'eventType' in event && ' · ' + eventText(event, actorId)}</small>
      </li></Fragment>;
    }
    const own = m.authorId === actorId;
    const note = m.visibility === 'INTERNAL';
    const author = own ? 'Bạn' : m.authorName || (m.authorRole === 'CUSTOMER' ? 'Khách hàng' : 'Nhân viên hỗ trợ');
    // A run of messages from one person reads as a block: only the first repeats the name.
    const follows = !newDay && previous.message?.authorId === m.authorId && previous.message.visibility === m.visibility;
    return <Fragment key={m.id}>{day}
      <li className={['tk-message', own && 'own', follows && 'follows', note ? 'note' : m.authorRole.toLowerCase()].filter(Boolean).join(' ')}>
        <small><span className={follows ? 'sr-only' : undefined}>{note && 'Ghi chú nội bộ · '}{author} · </span>{formatClock(at)}</small>
        <p>{m.body.trim()}</p>
      </li></Fragment>;
  })}</ol>;
}

// The AI panel starts open on wide screens, until the agent closes it.
let panelDismissed = false;
const wide = window.matchMedia('(min-width: 1440px)');
const docked = window.matchMedia('(min-width: 1280px)');

type ComposerProps = {
  id: string; ticketNumber: string; staff: boolean; busy: boolean; readOnly: boolean; requiresAssignment: boolean;
  copilotSlot?: HTMLDivElement | null;
  startCopilotClosed?: boolean;
  summary: ReturnType<typeof useTicketSummary>;
  actorId: string;
  canRateFeedback: boolean;
  onSend: (body: string, visibility: MessageVisibility, suggestionId?: string) => Promise<boolean>;
};

export function Composer({ id, ticketNumber, staff, busy, readOnly, requiresAssignment, copilotSlot, startCopilotClosed, summary, actorId, canRateFeedback, onSend }: ComposerProps) {
  const { draft, setDraft } = useReplyDraft(actorId, id);
  const [visibility, setVisibility] = useState<MessageVisibility>('PUBLIC');
  const [sent, setSent] = useState<MessageVisibility>();
  const [view, setView] = useState<CopilotView>(() => staff && !readOnly && !startCopilotClosed && wide.matches && !panelDismissed ? 'suggestion' : null);
  const [pendingDiscard, setPendingDiscard] = useState<{ id: string; step: 'confirm' | 'error' } | null>(null);
  const [citation, setCitation] = useState<{ source: AISuggestionCitationDto; suggestionId: string } | null>(null);
  const [desktop, setDesktop] = useState(() => docked.matches);
  const textarea = useRef<HTMLTextAreaElement>(null);
  const trigger = useRef<HTMLButtonElement>(null);
  const panelId = useId();
  const copilot = useCopilot(id);
  const current = copilot.current;
  const internal = visibility === 'INTERNAL';
  const stale = !internal && !!draft.suggestionId && draft.staleSuggestionId === draft.suggestionId;
  const locked = busy || copilot.discarding || !!draft.sending;
  useEffect(() => {
    const resize = () => setDesktop(docked.matches);
    docked.addEventListener('change', resize);
    return () => docked.removeEventListener('change', resize);
  }, []);

  // An already open panel still needs its history count; later openings load it on click.
  useEffect(() => { if (view) void copilot.loadHistory(); }, [copilot.loadHistory]);

  function closePanel(focusComposer = false) {
    setPendingDiscard(null);
    setView(null);
    requestAnimationFrame(() => (focusComposer ? textarea : trigger).current?.focus());
  }

  function insert() {
    if (locked || current?.status !== 'GENERATED' || !current.suggestedText) return;
    const text = stripCitationMarks(current.suggestedText, current.citations);
    if (draft.PUBLIC.trim() && draft.PUBLIC !== text &&
        !window.confirm('Thay nội dung đang soạn bằng gợi ý AI?')) return;
    setDraft(previous => ({ ...previous, PUBLIC: text, suggestionId: current.id }));
    if (wide.matches) requestAnimationFrame(() => textarea.current?.focus());
    else closePanel(true);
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
    <p className="sr-only" role="status">
      {draft.sending ? (draft.sending === 'INTERNAL' ? 'Đang lưu ghi chú…' : 'Đang gửi phản hồi…')
        : sent === 'INTERNAL' ? 'Đã lưu ghi chú.' : sent === 'PUBLIC' ? 'Đã gửi phản hồi.' : ''}
    </p>
    {staff ? <div className="tk-actions">
      {!readOnly && <>
        <button disabled={locked} aria-pressed={!internal} onClick={() => setVisibility('PUBLIC')}>Trả lời khách</button>
        <button disabled={locked} aria-pressed={internal} onClick={() => { setVisibility('INTERNAL'); setView(null); setPendingDiscard(null); }}>Ghi chú nội bộ</button>
      </>}
      {!internal && <button className="tk-ai-trigger" ref={trigger} disabled={locked} aria-controls={panelId} aria-expanded={!!view}
        onClick={() => { panelDismissed = !!view; if (view) closePanel(); else { setView(readOnly && !summary.data ? 'history' : 'suggestion'); void copilot.loadHistory(); } }}>
        {readOnly && !summary.data ? 'Lịch sử gợi ý AI' : 'Trợ lý AI'}</button>}
    </div> : <h3>Trả lời nhân viên hỗ trợ</h3>}
    {staff && !internal && copilotSlot && createPortal(<>
      <AISuggestionCard id={panelId} ticketNumber={ticketNumber} isDesktop={desktop} view={view}
        current={current} history={copilot.history} historyStatus={copilot.historyStatus} summary={summary}
        isGenerating={copilot.isGenerating} generateError={copilot.generateError} discarding={copilot.discarding}
        canRateFeedback={canRateFeedback} feedbackStatus={copilot.feedbackStatus} onRate={copilot.rate}
        canGenerate={!readOnly && !locked} readOnly={readOnly} discardStep={pendingDiscard?.step ?? null} onClose={() => { panelDismissed = true; closePanel(); }}
        onToggleHistory={() => {
          setPendingDiscard(null);
          if (view === 'history') setView('suggestion');
          else { setView('history'); void copilot.loadHistory(); }
        }}
        onReloadHistory={copilot.loadHistory} onSelect={key => { copilot.select(key); setPendingDiscard(null); setView('suggestion'); }}
        onGenerate={copilot.generate} onInsert={requiresAssignment ? undefined : insert}
        onDiscard={() => { if (current) setPendingDiscard({ id: current.id, step: 'confirm' }); }}
        onConfirmDiscard={discard} onCancelDiscard={() => setPendingDiscard(null)}
        onContinueManually={() => { setDraft(previous => ({ ...previous, suggestionId: undefined })); closePanel(true); }}
        onViewCitation={(source, suggestionId) => setCitation({ source, suggestionId })} />
      <CitationModal ticketId={id} citation={citation} onClose={() => setCitation(null)} />
    </>, copilotSlot)}
    {!internal && requiresAssignment && <p className="tk-notice">Phân công phiếu trước khi gửi phản hồi cho khách hàng.</p>}
    {!readOnly && (internal || !requiresAssignment) && <form {...vietnameseValidation} onSubmit={async e => {
      e.preventDefault();
      if (locked || stale || !draft[visibility].trim()) return;
      const source = internal ? undefined : draft.suggestionId;
      setSent(undefined);
      setDraft(previous => ({ ...previous, sending: visibility }));
      try {
        if (await onSend(draft[visibility], visibility, source)) {
          if (source) copilot.markApplied(source);
          setDraft(previous => internal ? { ...previous, INTERNAL: '' } : { ...previous, PUBLIC: '', suggestionId: undefined });
          setSent(visibility);
        }
      } finally {
        setDraft(previous => ({ ...previous, sending: undefined }));
      }
    }}>
      <textarea ref={textarea} aria-label={internal ? 'Nội dung ghi chú nội bộ' : 'Nội dung phản hồi'} required maxLength={5000}
        disabled={locked} value={draft[visibility]} placeholder={internal ? 'Nhập ghi chú cho nhóm xử lý…' : 'Nhập phản hồi…'}
        onChange={e => {
          const value = e.target.value;
          setDraft(previous => ({ ...previous, [visibility]: value, suggestionId: internal || value.trim() ? previous.suggestionId : undefined }));
        }} />
      {stale && <>
        <p role="alert">Phiếu vừa thay đổi. Vui lòng xem lại bản nháp trước khi gửi.</p>
        <button type="button" disabled={locked} onClick={() => {
          setDraft(previous => ({ ...previous, suggestionId: undefined }));
          textarea.current?.focus();
        }}>Tiếp tục soạn thủ công</button>
      </>}
      <footer><small>{internal ? 'Chỉ nhân viên phụ trách và quản trị viên xem được.' : staff ? 'Khách hàng xem được tin nhắn này.' : `Tin nhắn được lưu vào phiếu ${ticketNumber}.`}</small>
        <button className="tk-primary" disabled={locked || stale || !draft[visibility].trim()}>{draft.sending ? 'Đang gửi…' : internal ? 'Lưu ghi chú' : 'Gửi phản hồi'}</button>
      </footer>
    </form>}
  </section>;
}
