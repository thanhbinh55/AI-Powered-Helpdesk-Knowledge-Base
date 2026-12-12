import { ReactNode, useEffect, useRef, useState } from 'react';
import Markdown from 'react-markdown';
import remarkGfm from 'remark-gfm';
import { KnowledgeDocumentDto, PageMetadata } from '../../types/api';

export const DOCUMENT_PAGE_SIZE = 7;
export const CHUNK_PAGE_SIZE = 4;
export const MAX_TITLE_LENGTH = 200;
const MAX_POLLS = 60;
const POLL_INTERVAL_MS = 2000;

export const isProcessing = (document: KnowledgeDocumentDto) =>
  document.status === 'UPLOADED' || document.status === 'PROCESSING';
export const formatSize = (bytes: number) => bytes > 0 && bytes < 10_000 ? '< 0,01 MB'
  : `${new Intl.NumberFormat('vi-VN', { maximumFractionDigits: 2 }).format(bytes / 1_000_000)} MB`;
const errorMessage = (error: unknown) => error instanceof Error ? error.message : 'Không thể kết nối. Vui lòng thử lại.';

function articleUrl(value: string, key: string) {
  if (!value.trim()) return;
  try {
    const url = new URL(value, document.baseURI);
    const web = url.protocol === 'http:' || url.protocol === 'https:';
    if (key === 'src' ? web && url.origin === window.location.origin : web || url.protocol === 'mailto:') return value;
  } catch { /* Ignore malformed URLs. */ }
}

export function KnowledgeMarkdown({ children }: { children: string }) {
  return <Markdown remarkPlugins={[remarkGfm]} urlTransform={articleUrl} components={{
    a: ({ node: _node, ...props }) => props.href ? <a {...props} target="_blank" rel="noopener noreferrer" /> : <>{props.children}</>,
    img: ({ node: _node, ...props }) => props.src ? <img {...props} /> : <>{props.alt}</>,
    table: ({ node: _node, ...props }) => <div className="kb-markdown-table" tabIndex={0} role="region" aria-label="Bảng trong bài viết">
      <table {...props} />
    </div>,
  }}>{children}</Markdown>;
}

/** Cancels stale reads and polls pending ingestion serially for at most sixty reads per refresh. */
export function useKnowledgeResource<T>(load: (signal: AbortSignal) => Promise<T>, pollWhile?: (data: T) => boolean) {
  const [revision, setRevision] = useState(0);
  const [result, setResult] = useState<{
    load: typeof load; revision: number; data?: T; failure?: unknown; pollingStopped: boolean;
  }>();
  useEffect(() => {
    const controller = new AbortController();
    let timer: ReturnType<typeof setTimeout>;
    let polls = 0;
    const refresh = async () => {
      try {
        const data = await load(controller.signal);
        if (controller.signal.aborted) return;
        const pending = !!pollWhile?.(data);
        const pollingStopped = pending && ++polls >= MAX_POLLS;
        setResult({ load, revision, data, pollingStopped });
        if (pending && !pollingStopped) timer = setTimeout(refresh, POLL_INTERVAL_MS);
      } catch (error) {
        if (!controller.signal.aborted) setResult(previous => ({
          load, revision, data: previous?.load === load ? previous.data : undefined,
          failure: error, pollingStopped: false,
        }));
      }
    };
    void refresh();
    return () => { controller.abort(); clearTimeout(timer); };
  }, [load, pollWhile, revision]);
  const current = result?.load === load && result.revision === revision ? result : undefined;
  return { data: current?.data, failure: current?.failure,
    error: current?.failure == null ? undefined : errorMessage(current.failure), loading: !current,
    pollingStopped: !!current?.pollingStopped, reload: () => setRevision(value => value + 1) };
}

/** Prevents duplicate writes and ignores callbacks after navigation; the server may already have committed. */
export function useKnowledgeAction() {
  const active = useRef<AbortController | null>(null);
  const mounted = useRef(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  useEffect(() => {
    mounted.current = true;
    return () => { mounted.current = false; active.current?.abort(); };
  }, []);
  const run = async <T,>(work: (signal: AbortSignal) => Promise<T>, onSuccess: (value: T) => void) => {
    if (active.current) return;
    const controller = new AbortController();
    active.current = controller;
    setBusy(true);
    setError('');
    try {
      const value = await work(controller.signal);
      if (mounted.current) onSuccess(value);
    } catch (failure) {
      if (mounted.current && !controller.signal.aborted) setError(errorMessage(failure));
    } finally {
      active.current = null;
      if (mounted.current) setBusy(false);
    }
  };
  return { busy, error, run, clearError: () => setError('') };
}

/** Maps backend state onto Template 2's separate processing and publication axes. */
export function ProcessingStatus({ document }: { document: KnowledgeDocumentDto }) {
  const text = { UPLOADED: 'Đã tải lên', PROCESSING: 'Đang xử lý', READY: 'Sẵn sàng', FAILED: 'Thất bại', ARCHIVED: 'Sẵn sàng' };
  return <span role="status" className={`kb-processing kb-processing-${document.status.toLowerCase()}`}>{text[document.status]}</span>;
}

export function PublicationStatus({ document }: { document: KnowledgeDocumentDto }) {
  if (document.status === 'ARCHIVED') return <span className="kb-stamp kb-stamp-archived">ĐÃ LƯU TRỮ</span>;
  if (document.status !== 'READY') return <span aria-label="Chưa công bố">—</span>;
  return document.published ? <span className="kb-stamp">ĐÃ CÔNG BỐ</span> : <span>Chưa công bố</span>;
}

export function FailureReason({ code }: { code?: string | null }) {
  const reasons: Record<string, string> = {
    UNSUPPORTED_SCANNED_PDF: 'PDF bản quét chỉ có ảnh chưa được hỗ trợ. Hãy tải PDF có lớp chữ, TXT hoặc MD.',
    OCR_NO_TEXT: 'Không nhận diện được văn bản từ PDF bản quét. Hãy kiểm tra chất lượng ảnh quét hoặc tải tệp rõ nét hơn.',
    OCR_PAGE_LIMIT_EXCEEDED: 'PDF bản quét vượt quá giới hạn số trang hỗ trợ OCR (tối đa 20 trang). Hãy chia nhỏ tệp.',
    OCR_FAILED: 'Nhận diện chữ (OCR) thất bại do lỗi tạm thời. Vui lòng thử lại sau.',
    EMPTY_DOCUMENT: 'Tệp không có nội dung văn bản.',
    DOCUMENT_LIMIT_EXCEEDED: 'Tài liệu quá dài để xử lý. Hãy chia thành các tệp nhỏ hơn.',
    AI_RATE_LIMITED: 'Dịch vụ xử lý đang quá tải. Vui lòng thử lại sau.',
    AI_PROVIDER_TIMEOUT: 'Quá thời gian xử lý. Vui lòng thử lại.',
    AI_PROVIDER_ERROR: 'Dịch vụ xử lý tạm thời không khả dụng. Vui lòng thử lại sau.',
  };
  return <p className="kb-error">{reasons[code ?? ''] ?? 'Không thể xử lý tài liệu. Vui lòng thử lại hoặc chọn tệp khác.'}</p>;
}

export function LoadError({ error, onRetry }: { error: string; onRetry: () => void }) {
  return <div className="kb-alert" role="alert"><p>{error}</p><button onClick={onRetry}>Tải lại</button></div>;
}

export function PollingNotice({ onRefresh }: { onRefresh: () => void }) {
  return <p className="kb-notice" role="status">Tài liệu vẫn đang xử lý. Đã tạm dừng cập nhật tự động.{' '}
    <button className="kb-link" onClick={onRefresh}>Kiểm tra lại</button></p>;
}

export function Pagination({ page, onChange, unit }: { page: PageMetadata; onChange: (page: number) => void; unit: string }) {
  return <footer className="kb-pagination">
    <span>{page.totalElements ? `Hiển thị ${page.number * page.size + 1}–${Math.min((page.number + 1) * page.size, page.totalElements)} trên ${page.totalElements} ${unit}` : `Chưa có ${unit}`}</span>
    <div><button disabled={page.number === 0} onClick={() => onChange(page.number - 1)}>Trang trước</button>
      <button disabled={page.number + 1 >= page.totalPages} onClick={() => onChange(page.number + 1)}>Trang sau</button></div>
  </footer>;
}

/** Native dialog provides focus trapping, Escape handling and focus restoration. */
export function ArchiveDialog({ document, busy, error, onClose, onConfirm }: {
  document: KnowledgeDocumentDto; busy: boolean; error: string; onClose: () => void; onConfirm: () => void;
}) {
  const ref = useRef<HTMLDialogElement>(null);
  useEffect(() => {
    const dialog = ref.current!;
    dialog.showModal();
    return () => dialog.close();
  }, []);
  const close = () => { ref.current?.close(); onClose(); };
  return <dialog ref={ref} className="kb-dialog" aria-labelledby="kb-archive-title"
    onCancel={event => { event.preventDefault(); if (!busy) close(); }}>
    <span className="kb-label">PHIẾU LƯU TRỮ TÀI LIỆU</span>
    <h2 id="kb-archive-title">Lưu trữ tài liệu?</h2><strong>{document.title}</strong>
    <p>Tài liệu sẽ ngừng xuất hiện trong tìm kiếm và các gợi ý AI mới. Các trích dẫn trong lịch sử vẫn được giữ lại.</p>
    {error && <p role="alert" className="kb-error">{error}</p>}
    <footer><button autoFocus disabled={busy} onClick={close}>Hủy</button>
      <button className="kb-primary" disabled={busy} onClick={onConfirm}>{busy ? 'Đang lưu trữ…' : 'Xác nhận lưu trữ'}</button></footer>
  </dialog>;
}

export function DocumentCard({ number, children, pageNumber, highlighted = false }: {
  number: number; children: ReactNode; pageNumber?: number | null; highlighted?: boolean;
}) {
  const card = useRef<HTMLElement>(null);
  useEffect(() => {
    if (highlighted) card.current?.scrollIntoView({ block: 'nearest' });
  }, [highlighted]);
  return <article ref={card} className={`kb-document-card${highlighted ? ' kb-highlighted' : ''}`}>
    <p className="kb-card-label">Đoạn {number}{pageNumber != null && ` · Trang ${pageNumber}`}</p>
    {children}
  </article>;
}
