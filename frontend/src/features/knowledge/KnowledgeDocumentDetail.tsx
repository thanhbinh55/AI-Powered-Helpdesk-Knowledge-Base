import { useCallback, useState } from 'react';
import { plainText } from '../../lib/plainText';
import { formatTime } from '../../lib/formatTime';
import { knowledgeApi } from '../../services/knowledgeApi';
import { KnowledgeVersionDto } from '../../types/api';
import { ArchiveDialog, CHUNK_PAGE_SIZE, DocumentCard, FailureReason, formatSize, isProcessing, KnowledgeMarkdown,
  LoadError, Pagination, PollingNotice, ProcessingStatus, PublicationStatus, useKnowledgeAction, useKnowledgeResource } from './knowledgeView';

/** K03/K06 rechecks visibility and displays indexed sections or the current ingestion failure. */
export function KnowledgeDocumentDetail({ id, initialPage, highlightedChunkId, isAdmin, onEdit }: {
  id: string; initialPage: number; highlightedChunkId: string; isAdmin: boolean; onEdit: () => void;
}) {
  const [page, setPage] = useState(initialPage);
  const [confirmArchive, setConfirmArchive] = useState(false);
  const [notice, setNotice] = useState('');
  const [tab, setTab] = useState<'content' | 'versions'>('content');
  const [versionsOpened, setVersionsOpened] = useState(false);
  const [choice, setChoice] = useState<boolean>();
  const load = useCallback((signal: AbortSignal) => knowledgeApi.getDocument(id, page, CHUNK_PAGE_SIZE, signal), [id, page]);
  const { data: document, error, loading, pollingStopped, reload } = useKnowledgeResource(load, isProcessing);
  const loadVersions = useCallback((signal: AbortSignal) => versionsOpened
    ? knowledgeApi.listVersions(id, signal) : Promise.resolve([]), [id, versionsOpened]);
  const versions = useKnowledgeResource(loadVersions);
  const action = useKnowledgeAction();
  const feedback = useKnowledgeAction();
  const completed = (message: string) => { setNotice(message); setConfirmArchive(false); reload(); };
  if (loading) return <p role="status">Đang tải tài liệu…</p>;
  if (error) return <LoadError error={error} onRetry={reload} />;
  if (!document) return null;
  const pending = isProcessing(document);
  const canRetry = document.status === 'FAILED' && document.attempts < document.maxAttempts;
  // Existing servers omit all article metadata, including a null content field for uploaded files.
  const supportsArticles = document.content !== undefined || document.viewCount !== undefined ||
    document.category !== undefined || document.tags !== undefined;
  const selectTab = (next: typeof tab) => {
    setTab(next);
    if (next === 'versions') setVersionsOpened(true);
  };
  return <>
    <header className="kb-heading kb-heading-actions"><div><h1>{document.title}</h1>
      <p>{document.status === 'ARCHIVED' ? 'Tài liệu đã lưu trữ. Các trích dẫn cũ vẫn được giữ trong lịch sử.'
        : document.published ? 'Đang được trợ lý AI dùng làm nguồn. Lưu trữ khi chính sách không còn áp dụng.'
        : 'Tài liệu chỉ xuất hiện trong tìm kiếm sau khi xử lý xong và được công bố.'}</p></div>
      {isAdmin && document.status !== 'ARCHIVED' && <div className="kb-actions">
        {document.status === 'READY' && !document.published && <button className="kb-primary" disabled={action.busy}
          onClick={() => action.run(signal => knowledgeApi.publishDocument(id, signal), () => completed('Đã công bố tài liệu.'))}>Công bố tài liệu</button>}
        {document.content != null && !pending && <button disabled={action.busy} onClick={onEdit}>Sửa bài</button>}
        <button disabled={action.busy} onClick={() => setConfirmArchive(true)}>Lưu trữ tài liệu</button>
      </div>}
    </header>
    {notice && <p className="kb-success" role="status">{notice}</p>}
    {action.error && !confirmArchive && <p className="kb-alert" role="alert">{action.error}</p>}
    {pollingStopped && <PollingNotice onRefresh={reload} />}
    <dl className="kb-document-meta">
      <div><dt>TỆP</dt><dd>{document.originalFilename}</dd></div>
      <div><dt>DUNG LƯỢNG</dt><dd>{formatSize(document.sizeBytes)} · {document.chunkCount} đoạn</dd></div>
      <div><dt>TẢI LÊN</dt><dd>{formatTime(document.createdAt)}</dd></div>
      <div><dt>XỬ LÝ</dt><dd><ProcessingStatus document={document} /></dd></div>
      <div><dt>CÔNG BỐ</dt><dd><PublicationStatus document={document} /></dd></div>
      {document.viewCount != null && <div><dt>LƯỢT XEM</dt><dd>{document.viewCount.toLocaleString('vi-VN')}</dd></div>}
    </dl>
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
      {supportsArticles && document.published && <section className="kb-feedback" aria-labelledby="kb-feedback-title">
        <div className="kb-actions"><h2 id="kb-feedback-title">Bài viết có hữu ích?</h2>
          {[true, false].map(helpful => <button key={String(helpful)} aria-pressed={choice === helpful}
            disabled={feedback.busy || (choice === helpful && !feedback.error)}
            onClick={() => feedback.run(signal => knowledgeApi.sendFeedback(id, helpful, signal), () => setChoice(helpful))}>
            {helpful ? 'Có' : 'Không'}</button>)}</div>
        {feedback.busy && <p className="kb-caption" role="status">Đang gửi đánh giá…</p>}
        {feedback.error && <p className="kb-error" role="alert">{feedback.error}</p>}
        {!feedback.busy && !feedback.error && choice !== undefined && <p className="kb-caption" role="status">Cảm ơn bạn đã đánh giá.</p>}
      </section>}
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
        <Pagination page={document.chunkPage} onChange={setPage} unit="đoạn" />
      </>}
    </div>
    {supportsArticles && <div id="kb-panel-versions" role="tabpanel" aria-labelledby="kb-tab-versions" hidden={tab !== 'versions'}>
      {versionsOpened && (versions.loading ? <p role="status">Đang tải lịch sử phiên bản…</p>
        : versions.error ? <LoadError error={versions.error} onRetry={versions.reload} />
        : versions.data?.length ? <ArticleVersions versions={versions.data} />
        : <p className="kb-empty" role="status">Chưa có phiên bản nào.</p>)}
    </div>}
    {confirmArchive && <ArchiveDialog document={document} busy={action.busy} error={action.error}
      onClose={() => setConfirmArchive(false)} onConfirm={() => action.run(signal => knowledgeApi.archiveDocument(id, signal),
        () => completed('Đã lưu trữ tài liệu. Các trích dẫn trong lịch sử được giữ nguyên.'))} />}
  </>;
}

function ArticleVersions({ versions }: { versions: KnowledgeVersionDto[] }) {
  return <ol className="kb-versions">{[...versions].sort((a, b) => b.versionNumber - a.versionNumber).map(version => {
    const label = <><strong>Phiên bản {version.versionNumber} · {version.title}</strong>
      <span className="kb-caption">{version.createdByName && `${version.createdByName} · `}
        <time dateTime={version.createdAt}>{formatTime(version.createdAt)}</time></span></>;
    return <li key={version.versionNumber}>{version.content == null ? <div className="kb-version-label">{label}</div>
      : <details><summary className="kb-version-label">{label}</summary>
        <div className="kb-markdown"><KnowledgeMarkdown>{version.content}</KnowledgeMarkdown></div></details>}</li>;
  })}</ol>;
}
