import { useCallback, useMemo, useRef, useState } from 'react';
import { plainText } from '../../lib/plainText';
import { formatTime } from '../../lib/formatTime';
import { isArticleUnavailable, knowledgeApi } from '../../services/knowledgeApi';
import { KnowledgeVersionDto } from '../../types/api';
import { diffLines } from './diffLines';
import { ArchiveDialog, CHUNK_PAGE_SIZE, DocumentCard, FailureReason, formatSize, isProcessing, KnowledgeMarkdown,
  LoadError, Pagination, PollingNotice, ProcessingStatus, PublicationStatus, useKnowledgeAction, useKnowledgeResource } from './knowledgeView';

export type DocumentDetailView = { tab: 'content' | 'versions'; expandedVersions: number[] };
const initialView: DocumentDetailView = { tab: 'content', expandedVersions: [] };

/** K03/K06 rechecks visibility and displays indexed sections or the current ingestion failure. */
export function KnowledgeDocumentDetail({ id, initialPage, highlightedChunkId, isAdmin, detailView = initialView, onViewChange, onSearchAgain, onEdit }: {
  id: string; initialPage: number; highlightedChunkId: string; isAdmin: boolean; onEdit: () => void;
  detailView?: DocumentDetailView; onViewChange: (view: DocumentDetailView) => void; onSearchAgain?: () => void;
}) {
  const [page, setPage] = useState(initialPage);
  const [confirmArchive, setConfirmArchive] = useState(false);
  const [notice, setNotice] = useState('');
  const { tab, expandedVersions } = detailView;
  const [versionsOpened, setVersionsOpened] = useState(false);
  const load = useCallback((signal: AbortSignal) => knowledgeApi.getDocument(id, page, CHUNK_PAGE_SIZE, signal), [id, page]);
  const { data: document, error, failure, loading, pollingStopped, reload } = useKnowledgeResource(load, isProcessing);
  const shouldLoadVersions = versionsOpened || tab === 'versions';
  const loadVersions = useCallback((signal: AbortSignal) => shouldLoadVersions
    ? knowledgeApi.listVersions(id, signal) : Promise.resolve([]), [id, shouldLoadVersions]);
  const versions = useKnowledgeResource(loadVersions);
  const action = useKnowledgeAction();
  const statusRef = useRef<HTMLParagraphElement>(null);
  const completed = (message: string) => { setNotice(message); setConfirmArchive(false); reload(); };
  const working = action.busy && !confirmArchive;
  const progress = working && document?.status === 'READY' && !document.published ? 'Đang công bố tài liệu…'
    : working && document?.status === 'FAILED' ? 'Đang gửi yêu cầu xử lý lại…' : '';
  const status = <p ref={statusRef} role="status" tabIndex={-1}
    className={progress ? 'kb-caption' : notice ? 'kb-success' : 'sr-only'}>{progress || notice}</p>;
  if (loading) return <>{status}<p role="status">Đang tải tài liệu…</p></>;
  if (onSearchAgain && (isArticleUnavailable(failure) || (document && (document.status !== 'READY' || !document.published)))) {
    return <>{status}<div className="kb-alert" role="alert"><p>Tài liệu không còn khả dụng.</p>
      <button onClick={onSearchAgain}>Tìm kiếm lại</button></div></>;
  }
  if (error && !document) return <>{status}<LoadError error={error} onRetry={reload} /></>;
  if (!document) return null;
  const pending = isProcessing(document);
  const canRetry = document.status === 'FAILED' && document.attempts < document.maxAttempts;
  // Only web articles have editable Markdown and a version history; uploads keep content=null.
  const supportsArticles = document.content != null;
  const selectTab = (next: typeof tab) => {
    if (next !== tab) onViewChange({ ...detailView, tab: next });
    if (next === 'versions') setVersionsOpened(true);
  };
  return <>
    {status}
    <header className="kb-heading kb-heading-actions"><div><h1>{document.title}</h1>
      <p>{document.status === 'ARCHIVED' ? 'Tài liệu đã lưu trữ. Các trích dẫn cũ vẫn được giữ trong lịch sử.'
        : document.published ? 'Tài liệu đã công bố và có thể được trợ lý AI trích dẫn.'
        : 'Tài liệu chỉ xuất hiện trong tìm kiếm sau khi xử lý xong và được công bố.'}</p></div>
      {isAdmin && document.status !== 'ARCHIVED' && <div className="kb-actions">
        {document.status === 'READY' && !document.published && <button className="kb-primary" aria-disabled={action.busy}
          onClick={event => {
            if (action.busy) return;
            const trigger = event.currentTarget;
            void action.run(signal => knowledgeApi.publishDocument(id, signal), () => {
              if (trigger.ownerDocument.activeElement === trigger) statusRef.current?.focus();
              completed('Đã công bố tài liệu.');
            });
          }}>Công bố tài liệu</button>}
        {document.content != null && !pending && <button disabled={action.busy} onClick={onEdit}>Sửa bài</button>}
        <button disabled={action.busy}
          onClick={() => { action.clearError(); setConfirmArchive(true); }}>Lưu trữ tài liệu</button>
      </div>}
    </header>
    {error && <LoadError error={error} onRetry={reload} />}
    {action.error && !confirmArchive && <p className="kb-alert" role="alert">{action.error}</p>}
    {pollingStopped && <PollingNotice onRefresh={reload} />}
    <div className="kb-document-meta">
      <dl className="kb-meta-summary">
        <div><dt>XỬ LÝ</dt><dd><ProcessingStatus document={document} /></dd></div>
        <div><dt>CÔNG BỐ</dt><dd><PublicationStatus document={document} /></dd></div>
        {document.viewCount != null && <div><dt>LƯỢT XEM</dt><dd>{document.viewCount.toLocaleString('vi-VN')}</dd></div>}
        {document.helpfulCount != null && document.notHelpfulCount != null && <div><dt>HỮU ÍCH</dt>
          <dd>{document.helpfulCount.toLocaleString('vi-VN')} / {(document.helpfulCount + document.notHelpfulCount).toLocaleString('vi-VN')} lượt</dd></div>}
      </dl>
      <dl className="kb-meta-file">
        <div><dt>Tệp</dt><dd>{document.originalFilename} <span>· {formatSize(document.sizeBytes)}{document.chunkCount != null && ` · ${document.chunkCount} đoạn`}</span></dd></div>
        <div><dt>Tải lên</dt><dd><time dateTime={document.createdAt}>{formatTime(document.createdAt)}</time></dd></div>
      </dl>
      {(document.category || !!document.tags?.length) && <div className="kb-taxonomy">
        {document.category && <span className="kb-category">{document.category}</span>}
        {document.tags?.map(tag => <span className="kb-tag" key={tag}>{tag}</span>)}
      </div>}
    </div>
    {supportsArticles && <div className="kb-nav kb-detail-tabs" role="tablist" aria-label="Chi tiết tài liệu"
      onKeyDown={event => {
        const next = { ArrowLeft: tab === 'content' ? 'versions' : 'content', ArrowRight: tab === 'content' ? 'versions' : 'content',
          Home: 'content', End: 'versions' }[event.key] as typeof tab | undefined;
        if (!next) return;
        event.preventDefault();
        selectTab(next);
        event.currentTarget.querySelector<HTMLButtonElement>(`#kb-tab-${next}`)?.focus();
      }}>
      <button id="kb-tab-content" role="tab" aria-selected={tab === 'content'} tabIndex={tab === 'content' ? 0 : -1}
        aria-controls="kb-panel-content" onClick={() => selectTab('content')}>Nội dung</button>
      <button id="kb-tab-versions" role="tab" aria-selected={tab === 'versions'} tabIndex={tab === 'versions' ? 0 : -1}
        aria-controls="kb-panel-versions" onClick={() => selectTab('versions')}>Lịch sử phiên bản</button>
    </div>}
    <div id="kb-panel-content" role={supportsArticles ? 'tabpanel' : undefined} aria-labelledby={supportsArticles ? 'kb-tab-content' : undefined}
      hidden={supportsArticles && tab !== 'content'}>
      {document.content != null && <article className="kb-markdown kb-article-content"><KnowledgeMarkdown>{document.content}</KnowledgeMarkdown></article>}
      {(pending || document.status === 'FAILED') && <div className="kb-progress-panel">
        <h2 className="kb-label">TIẾN TRÌNH XỬ LÝ</h2>
        <ol className="kb-progress"><li className="kb-done">Đã tải lên</li>
          <li className={document.status === 'FAILED' ? 'kb-failed' : document.status === 'PROCESSING' ? 'kb-current' : ''}>
            {document.status === 'FAILED' ? 'Xử lý thất bại' : document.status === 'UPLOADED' ? 'Chờ xử lý' : 'Đang xử lý'}</li>
          <li>Sẵn sàng</li><li>Công bố</li></ol>
        <p>Lần thử {document.attempts}/{document.maxAttempts}</p>
        {pending ? <p>{document.status === 'UPLOADED' ? 'Đang chờ đến lượt xử lý.' : 'Tài liệu đang được xử lý. Kết quả sẽ tự cập nhật.'}</p>
          : <><FailureReason code={document.failureCode} />
            {isAdmin && <><button className="kb-primary" disabled={!canRetry || action.busy}
              onClick={() => action.run(signal => knowledgeApi.retryIngestion(id, signal), () => completed('Đã xếp lượt thử lại.'))}>
              {action.busy ? 'Đang gửi…' : 'Thử lại xử lý'}</button>
              {!canRetry && <p>Đã hết {document.maxAttempts} lần thử. Hãy kiểm tra và tải lại tài liệu phù hợp.</p>}</>}
          </>}
      </div>}
      {(document.status === 'READY' || document.status === 'ARCHIVED') && <>
        <h2 className="kb-section-title">Đoạn đã lập chỉ mục</h2>
        <p className="kb-caption">Nội dung nguồn theo từng đoạn, kèm số trang nếu có.</p>
        <div className="kb-cards">{document.chunks.map(chunk => <DocumentCard key={chunk.id} number={chunk.chunkIndex + 1}
          pageNumber={chunk.pageNumber} highlighted={chunk.id === highlightedChunkId}>
          <p className="kb-excerpt">{plainText(chunk.content)}</p>
        </DocumentCard>)}</div>
        {!document.chunks.length && <p className="kb-empty">Chưa có đoạn văn bản.</p>}
        {document.chunkPage.totalElements > 0 && <Pagination page={document.chunkPage} onChange={setPage} unit="đoạn" />}
      </>}
    </div>
    {supportsArticles && <div id="kb-panel-versions" role="tabpanel" aria-labelledby="kb-tab-versions" hidden={tab !== 'versions'}>
      {shouldLoadVersions && (versions.loading ? <p role="status">Đang tải lịch sử phiên bản…</p>
        : versions.error ? <LoadError error={versions.error} onRetry={versions.reload} />
        : versions.data?.length ? <ArticleVersions versions={versions.data} expandedVersions={expandedVersions}
          onToggle={(number, open) => onViewChange({ ...detailView, expandedVersions: open
            ? [...expandedVersions, number] : expandedVersions.filter(version => version !== number) })} />
        : <p className="kb-empty" role="status">Chưa có phiên bản nào.</p>)}
    </div>}
    {confirmArchive && <ArchiveDialog document={document} busy={action.busy} error={action.error}
      onClose={() => { action.clearError(); setConfirmArchive(false); }} onConfirm={() => action.run(signal => knowledgeApi.archiveDocument(id, signal),
        () => completed('Đã lưu trữ tài liệu. Các trích dẫn trong lịch sử được giữ nguyên.'))} />}
  </>;
}

function ArticleVersions({ versions, expandedVersions, onToggle }: {
  versions: KnowledgeVersionDto[]; expandedVersions: number[]; onToggle: (number: number, open: boolean) => void;
}) {
  const ordered = [...versions].sort((a, b) => b.versionNumber - a.versionNumber);
  return <ol className="kb-versions">{ordered.map((version, index) => {
    const label = <><strong>Phiên bản {version.versionNumber} · {version.title}</strong>
      <span className="kb-caption">{version.createdByName && `${version.createdByName} · `}
        <time dateTime={version.createdAt}>{formatTime(version.createdAt)}</time></span></>;
    const older = ordered.slice(index + 1).find(item => item.content != null)?.content;
    return <li key={version.versionNumber}>{version.content == null ? <div className="kb-version-label">{label}</div>
      : <ArticleVersion label={label} content={version.content} older={older} open={expandedVersions.includes(version.versionNumber)}
        onToggle={open => onToggle(version.versionNumber, open)} />}</li>;
  })}</ol>;
}

function ArticleVersion({ label, content, older, open, onToggle }: {
  label: JSX.Element; content: string; older?: string | null; open: boolean; onToggle: (open: boolean) => void;
}) {
  const [showFull, setShowFull] = useState(false);
  const lines = useMemo(() => open && older != null ? diffLines(older, content) : [], [open, older, content]);
  return <details open={open} onToggle={event => { if (event.currentTarget.open !== open) onToggle(event.currentTarget.open); }}>
    <summary className="kb-version-label">{label}</summary>
    {open && (lines === null ? <div className="kb-markdown">
      <p className="kb-caption">Hai phiên bản quá dài để so sánh theo dòng.</p>
      <p><strong>Phiên bản trước</strong></p><pre>{older}</pre>
      <p><strong>Phiên bản đang xem</strong></p><pre>{content}</pre>
    </div> : <>
      {older != null && <button className="kb-version-toggle" onClick={() => setShowFull(value => !value)}>
        {showFull ? 'Xem thay đổi' : 'Xem toàn văn'}
      </button>}
      {older != null && !showFull ? <VersionChanges lines={lines} />
        : <div className="kb-markdown"><KnowledgeMarkdown>{content}</KnowledgeMarkdown></div>}
    </>)}
  </details>;
}

function VersionChanges({ lines }: { lines: NonNullable<ReturnType<typeof diffLines>> }) {
  return lines.length ? <ol className="kb-diff" aria-label="Thay đổi so với phiên bản trước">
    {lines.map((line, index) => <li key={index} className={`kb-diff-${line.kind}`}>
      {line.kind === 'gap' ? <span aria-label="Đã thu gọn các dòng không đổi">…</span> : <>
        <span aria-hidden="true">{line.kind === 'added' ? '+' : line.kind === 'removed' ? '−' : ' '}</span>
        {line.kind !== 'same' && <span className="sr-only">{line.kind === 'added' ? 'Thêm: ' : 'Xóa: '}</span>}
        <code>{line.text}</code>
      </>}
    </li>)}
  </ol> : <p className="kb-caption kb-diff-empty">Nội dung giống phiên bản trước.</p>;
}
