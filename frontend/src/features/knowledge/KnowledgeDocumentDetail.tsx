import { useCallback, useState } from 'react';
import { plainText } from '../../lib/plainText';
import { formatTime } from '../../lib/formatTime';
import { knowledgeApi } from '../../services/knowledgeApi';
import { ArchiveDialog, CHUNK_PAGE_SIZE, DocumentCard, FailureReason, formatSize, isProcessing,
  LoadError, Pagination, PollingNotice, ProcessingStatus, PublicationStatus, useKnowledgeAction, useKnowledgeResource } from './knowledgeView';

/** K03/K06 rechecks visibility and displays indexed sections or the current ingestion failure. */
export function KnowledgeDocumentDetail({ id, initialPage, highlightedChunkId, isAdmin, onEdit }: {
  id: string; initialPage: number; highlightedChunkId: string; isAdmin: boolean; onEdit: () => void;
}) {
  const [page, setPage] = useState(initialPage);
  const [confirmArchive, setConfirmArchive] = useState(false);
  const [notice, setNotice] = useState('');
  const load = useCallback((signal: AbortSignal) => knowledgeApi.getDocument(id, page, CHUNK_PAGE_SIZE, signal), [id, page]);
  const { data: document, error, loading, pollingStopped, reload } = useKnowledgeResource(load, isProcessing);
  const action = useKnowledgeAction();
  const completed = (message: string) => { setNotice(message); setConfirmArchive(false); reload(); };
  if (loading) return <p role="status">Đang tải tài liệu…</p>;
  if (error) return <LoadError error={error} onRetry={reload} />;
  if (!document) return null;
  const pending = isProcessing(document);
  const canRetry = document.status === 'FAILED' && document.attempts < document.maxAttempts;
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
    </dl>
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
    {confirmArchive && <ArchiveDialog document={document} busy={action.busy} error={action.error}
      onClose={() => setConfirmArchive(false)} onConfirm={() => action.run(signal => knowledgeApi.archiveDocument(id, signal),
        () => completed('Đã lưu trữ tài liệu. Các trích dẫn trong lịch sử được giữ nguyên.'))} />}
  </>;
}
