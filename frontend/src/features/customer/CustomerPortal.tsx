import { useCallback, useEffect, useId, useLayoutEffect, useRef, useState } from 'react';
import { ArrowLeft, ChevronDown, Paperclip, Plus, ThumbsUp } from 'lucide-react';
import { vietnameseValidation } from '../../lib/vietnameseValidation';
import { plainText } from '../../lib/plainText';
import { isArticleUnavailable, knowledgeApi } from '../../services/knowledgeApi';
import { ticketApi } from '../../services/ticketApi';
import { KnowledgeDocumentDetailDto, PublicArticleDto, TicketBackendStatus } from '../../types/api';
import { KnowledgeMarkdown } from '../knowledge/knowledgeView';
import { TicketDetail } from '../ticket/TicketDetail';
import { StatusStamp, TicketList } from '../ticket/TicketList';
import { currentActor, errorText, useLoad } from '../ticket/ticketView';
import '../ticket/tickets.css';
import '../qa/qa.css';

export type PortalView = { screen: 'list' } | { screen: 'create'; subject?: string } | { screen: 'detail'; id: string };

interface CustomerPortalProps {
  view: PortalView;
  visible: boolean;
  onNavigate: (view: PortalView, replace?: boolean) => void;
  onSendMessage: (ticketId: string, content: string) => Promise<void>;
}

function ArticleSuggestion({ article, document, read }: {
  article: PublicArticleDto; document?: KnowledgeDocumentDetailDto | null; read: (id: string) => void;
}) {
  const contentId = useId();
  const [expanded, setExpanded] = useState(false);
  const [feedback, setFeedback] = useState<'idle' | 'sending' | 'sent' | 'error'>('idle');
  const helpful = feedback === 'sent' || (document?.myVote ?? article.myVote) === true;
  const category = document?.category?.trim() || article.category?.trim();

  return <li>
    <button className="tk-article-title" type="button" aria-expanded={expanded} aria-controls={contentId}
      onClick={() => {
        if (!expanded) read(article.documentId);
        setExpanded(!expanded);
      }}>
      {article.title}<ChevronDown size={16} aria-hidden="true" />
    </button>
    <div id={contentId} hidden={!expanded} className="tk-article-excerpt qa-reading">
      {category && <span className="qa-category">{category}</span>}
      {document?.content?.trim() ? <div className="kb-markdown tk-article-markdown" role="region" aria-label={article.title} tabIndex={0}>
        <KnowledgeMarkdown>{document.content}</KnowledgeMarkdown>
      </div> : <p>{plainText(article.excerpt)}</p>}
      {document === undefined && expanded && <small role="status" className="sr-only">Đang tải bài viết…</small>}
      <div className="tk-article-feedback" role="group" aria-label="Bài viết có hữu ích?">
        <span aria-hidden="true">Bài viết có hữu ích?</span>
        <button className="tk-article-helpful" type="button" aria-pressed={helpful}
          aria-disabled={feedback === 'sending' || helpful}
          onClick={async () => {
            if (feedback === 'sending' || helpful) return;
            setFeedback('sending');
            try { await knowledgeApi.sendFeedback(article.documentId, true); setFeedback('sent'); }
            catch { setFeedback('error'); }
          }}><ThumbsUp size={16} aria-hidden="true" />Hữu ích</button>
      </div>
      {feedback === 'sending' && <small role="status">Đang gửi đánh giá…</small>}
      {feedback === 'sent' && <small role="status">Cảm ơn bạn đã đánh giá.</small>}
      {feedback === 'error' && !helpful && <p role="alert">Chưa gửi được đánh giá. Vui lòng thử lại.</p>}
    </div>
  </li>;
}

function attachmentError(file?: File) {
  if (!file) return '';
  if (!file.size) return 'Tệp đính kèm trống.';
  if (file.size > 10 * 1024 * 1024) return 'Tệp đính kèm vượt quá 10 MiB.';
  if (!/\.(png|jpe?g|pdf)$/i.test(file.name)) return 'Hãy chọn ảnh PNG, JPEG hoặc tệp PDF.';
  return '';
}

function CreateTicket({ initialSubject = '', onCreated, onBack }: { initialSubject?: string; onCreated: (id: string) => void; onBack: () => void }) {
  const [subject, setSubject] = useState(initialSubject);
  const [description, setDescription] = useState('');
  const [file, setFile] = useState<File>();
  const fileInput = useRef<HTMLInputElement>(null);
  const fileError = attachmentError(file);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [suggestions, setSuggestions] = useState<{ query: string; articles: PublicArticleDto[] }>();
  const [unavailable, setUnavailable] = useState<{ query: string; ids: Set<string> }>();
  const [documents, setDocuments] = useState(new Map<string, KnowledgeDocumentDetailDto | null>());
  const articleRequests = useRef(new Map<string, AbortController>());
  const subjectField = useRef<HTMLInputElement>(null);
  const descriptionField = useRef<HTMLTextAreaElement>(null);
  const query = subject.trim();
  const shortPrefill = !!initialSubject.trim() && initialSubject.trim().length < 5;
  const titleNeedsCorrection = shortPrefill && query.length < 5;
  const articles = suggestions?.query === query ? suggestions.articles.filter(article => !unavailable?.ids.has(article.documentId)) : [];
  useEffect(() => {
    if (shortPrefill) subjectField.current?.focus();
    else if (initialSubject.trim()) descriptionField.current?.focus();
  }, [initialSubject, shortPrefill]);
  useEffect(() => {
    const requests = articleRequests.current;
    return () => { requests.forEach(request => request.abort()); requests.clear(); };
  }, []);
  async function readArticle(id: string) {
    if (articleRequests.current.has(id)) return;
    const request = new AbortController();
    articleRequests.current.set(id, request);
    const document = await knowledgeApi.getDocument(id, 0, 1, request.signal).catch(error => {
      if (!request.signal.aborted && isArticleUnavailable(error)) {
        setUnavailable(previous => ({ query, ids: new Set(previous?.ids).add(id) }));
      }
      return null;
    });
    if (!request.signal.aborted) setDocuments(previous => new Map(previous).set(id, document));
  }
  useEffect(() => {
    setSuggestions(previous => previous?.query === query ? previous : undefined);
    if (query.length < 5) return;
    const request = new AbortController();
    const timer = window.setTimeout(async () => {
      try {
        const results = await knowledgeApi.searchPublic(query, 3, request.signal);
        if (!request.signal.aborted) setSuggestions({ query, articles: results.slice(0, 3) });
      } catch {
        // Search is optional while filling in the request.
      }
    }, 500);
    return () => { window.clearTimeout(timer); request.abort(); };
  }, [query, unavailable]);
  return <>
    <button className="tk-back" onClick={onBack} disabled={busy}><ArrowLeft size={16} aria-hidden="true" />Về danh sách</button>
    <div className="tk-columns"><form {...vietnameseValidation} className="tk-sheet" onSubmit={async e => {
      e.preventDefault();
      if (busy || fileError) return;
      setBusy(true);
      setError('');
      try { onCreated((await ticketApi.createTicket({ subject: subject.trim(), description: description.trim() }, file)).id); }
      catch (err) { setError(errorText(err)); }
      finally { setBusy(false); }
    }}>
      <span className="tk-kicker">Phiếu yêu cầu bảo hành</span><h1>Tạo yêu cầu</h1>
      <label>Tiêu đề<input ref={subjectField} required minLength={5} maxLength={150} value={subject} disabled={busy}
        aria-invalid={titleNeedsCorrection || undefined} aria-describedby={titleNeedsCorrection ? "tk-title-tip" : undefined}
        onChange={e => setSubject(e.target.value)} placeholder="Ví dụ: TV mất tiếng khi kết nối HDMI" /></label>
      {titleNeedsCorrection && <small id="tk-title-tip">Tiêu đề cần ít nhất 5 ký tự. Hãy bổ sung mô tả ngắn cho yêu cầu.</small>}
      <div className="sr-only" role="status">{articles.length > 0 ? `Có ${articles.length} bài viết có thể hữu ích.` : ''}</div>
      {unavailable?.query === query && <p className="qa-state" role="alert">Bài viết không còn khả dụng</p>}
      {articles.length > 0 && <section className="tk-article-suggestions">
        <h2>Có thể bạn cần</h2>
        <ul>{articles.map(article => <ArticleSuggestion key={article.documentId} article={article}
          document={documents.get(article.documentId)} read={readArticle} />)}</ul>
      </section>}
      <label>Mô tả vấn đề<textarea ref={descriptionField} required minLength={10} maxLength={5000} value={description} disabled={busy}
        onChange={e => setDescription(e.target.value)} aria-describedby="tk-description-tip" /></label>
      <small id="tk-description-tip">Tiêu đề từ 5 đến 150 ký tự, mô tả từ 10 đến 5.000 ký tự. Không gửi mật khẩu hoặc mã xác thực.</small>
      <div className="tk-attachment">
        <input ref={fileInput} hidden type="file" accept=".png,.jpg,.jpeg,.pdf" aria-label="Tệp đính kèm"
          disabled={busy} onChange={e => { setFile(e.target.files?.[0]); setError(''); }} />
        <button type="button" disabled={busy} onClick={() => fileInput.current?.click()} aria-describedby="tk-file-tip">
          <Paperclip size={16} aria-hidden="true" />{file ? 'Đổi tệp' : 'Đính kèm tệp'}
        </button>
        {file && <>
          <span>{file.name}</span>
          <button type="button" disabled={busy} onClick={() => {
            if (fileInput.current) fileInput.current.value = '';
            setFile(undefined);
            setError('');
          }}>Gỡ tệp</button>
        </>}
        <small id="tk-file-tip">Tùy chọn · 1 tệp PNG, JPEG hoặc PDF, tối đa 10 MiB.</small>
      </div>
      {fileError && <p role="alert">{fileError}</p>}
      {error && <p role="alert">{error}</p>}
      <footer><button type="button" onClick={onBack} disabled={busy}>Hủy</button>
        <button className="tk-primary" disabled={busy || !!fileError || subject.trim().length < 5 || description.trim().length < 10}>
        {busy ? 'Đang gửi…' : 'Gửi yêu cầu'}</button></footer>
    </form><aside className="tk-aside">
      <section className="tk-next"><h2>Sau khi gửi</h2>
        <p>Bạn nhận được mã phiếu để theo dõi yêu cầu và trao đổi với nhân viên ngay trong phiếu.</p></section>
      <PrepareNote />
    </aside></div>
  </>;
}

function PrepareNote() {
  return <section className="tk-note"><h2>Khi gửi yêu cầu, nên có sẵn</h2><ul>
    <li>Tên và model thiết bị</li>
    <li>Mô tả lỗi: xảy ra khi nào, đèn hoặc âm báo gì</li>
    <li>Các bước bạn đã thử</li>
  </ul></section>;
}

const stampGuide: [TicketBackendStatus, string][] = [
  ['OPEN', 'Chờ nhân viên nhận'],
  ['IN_PROGRESS', 'Nhân viên đang xử lý'],
  ['WAITING_CUSTOMER', 'Cần thêm thông tin'],
  ['RESOLVED', 'Chờ bạn xác nhận'],
  ['CLOSED', 'Yêu cầu đã kết thúc'],
];

function CustomerList({ name, revision, visible, open, create }: {
  name?: string; revision: number; visible: boolean; open: (id: string, button?: HTMLButtonElement) => void; create: () => void;
}) {
  const counts = useLoad(useCallback(async () => {
    if (!visible) return;
    return Promise.all([
      ticketApi.listTickets({ status: 'WAITING_CUSTOMER', size: 1 }),
      ticketApi.listTickets({ status: 'IN_PROGRESS', size: 1 }),
    ]);
  }, [revision, visible]), visible);
  const lastCounts = useRef(counts.data);
  if (counts.data) lastCounts.current = counts.data;
  const [waiting, active] = lastCounts.current?.map(result => result.page.totalElements) ?? [];
  return <><header className="tk-hero">
    <h1>{name ? `Xin chào, ${name.trim().split(/\s+/).pop()}` : 'Yêu cầu của tôi'}</h1>
    {!!(waiting || active) && <div className="tk-counters">
      {!!waiting && <span className="waiting">{waiting} yêu cầu cần bạn trả lời</span>}
      {!!active && <span>{active} yêu cầu đang xử lý</span>}</div>}
    <button className="tk-blank" onClick={create}><Plus size={18} aria-hidden="true" />Tạo yêu cầu mới</button>
    <span className="perforated-edge" aria-hidden="true" />
  </header><div className="tk-columns"><TicketList role="CUSTOMER" revision={revision} visible={visible} onSelect={(ticket, _, button) => open(ticket.id, button)} />
    <aside className="tk-aside"><PrepareNote />
      <section className="tk-info tk-guide"><h2>Cách đọc dấu trên phiếu</h2><dl>{stampGuide.map(([status, text]) =>
        <div key={status}><dt><StatusStamp status={status} customer /></dt><dd>{text}</dd></div>)}</dl></section>
    </aside></div></>;
}

export function CustomerPortal({ view, visible, onNavigate, onSendMessage }: CustomerPortalProps) {
  const actor = useLoad(currentActor);
  const [revision, setRevision] = useState(0);
  const listContent = useRef<HTMLDivElement>(null);
  const resumeList = useRef<{ scrollTop: number; row?: { button: HTMLButtonElement; top: number } }>();
  useLayoutEffect(() => {
    if (view.screen !== 'list' || !resumeList.current) return;
    const position = resumeList.current;
    const frame = requestAnimationFrame(() => {
      const row = position.row;
      const shell = listContent.current?.closest('.shell');
      if (row?.button.isConnected && !row.button.disabled) {
        if (shell) shell.scrollTop += row.button.getBoundingClientRect().top - row.top;
        row.button.focus({ preventScroll: true });
      } else {
        shell?.scrollTo(0, position.scrollTop);
        listContent.current?.querySelector<HTMLInputElement>('input[type=search]')?.focus({ preventScroll: true });
      }
    });
    return () => cancelAnimationFrame(frame);
  }, [view.screen]);
  const list = () => onNavigate({ screen: 'list' });
  const create = () => {
    if (view.screen === 'list') {
      resumeList.current = { scrollTop: listContent.current?.closest('.shell')?.scrollTop ?? 0 };
    }
    onNavigate({ screen: 'create' });
  };
  if (actor.error) return <main className="tk tk-customer"><p role="alert">{actor.error} <button onClick={actor.retry}>Thử lại</button></p></main>;
  if (!actor.data) return <main className="tk tk-customer">Đang tải cổng khách hàng…</main>;
  if (actor.data.role !== 'CUSTOMER') return <main className="tk tk-customer">Cổng này dành cho tài khoản khách hàng.</main>;
  return <main className="tk tk-customer"><div className="tk-container">
    <div ref={listContent} hidden={view.screen !== 'list'}>
      <CustomerList name={actor.data.fullName} revision={revision} visible={visible && view.screen === 'list'} open={(id, button) => {
        resumeList.current = {
          scrollTop: listContent.current?.closest('.shell')?.scrollTop ?? 0,
          row: button ? { button, top: button.getBoundingClientRect().top } : undefined,
        };
        onNavigate({ screen: 'detail', id });
      }} create={create} />
    </div>
    {view.screen === 'create' && <CreateTicket initialSubject={view.subject?.slice(0, 150)} onCreated={id => onNavigate({ screen: 'detail', id }, true)} onBack={list} />}
    {view.screen === 'detail' && <TicketDetail key={view.id} id={view.id} role="CUSTOMER" actorId={actor.data.id} onBack={list}
      onSend={body => onSendMessage(view.id, body)}
      onChange={() => setRevision(n => n + 1)} onCreate={create} />}
  </div></main>;
}
