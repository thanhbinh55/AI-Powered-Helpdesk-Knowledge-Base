import { useCallback, useEffect, useRef, useState } from 'react';
import { useHistoryState } from '../../lib/useHistoryState';
import { formatTime } from '../../lib/formatTime';
import { knowledgeApi } from '../../services/knowledgeApi';
import { KNOWLEDGE_CATEGORIES, KnowledgeDocumentDto, PageResponse } from '../../types/api';
import { ArchiveDialog, DOCUMENT_PAGE_SIZE, formatSize, isProcessing, LoadError,
  Pagination, PollingNotice, ProcessingStatus, PublicationStatus, useKnowledgeAction, useKnowledgeResource } from './knowledgeView';

const hasPendingDocuments = (result: PageResponse<KnowledgeDocumentDto>) => result.data.some(isProcessing);

/** K04 presents the server's paginated ledger with separate lifecycle and publication columns. */
export function KnowledgeLedger({ onOpen, onUpload, onCompose }: {
  onOpen: (id: string) => void; onUpload: () => void; onCompose: () => void;
}) {
  const [filter, setFilter] = useHistoryState('knowledgeLedger', { page: 0, category: '', tag: '' });
  const { page, category, tag } = filter;
  const [tagDraft, setTagDraft] = useState(tag);
  useEffect(() => setTagDraft(tag), [tag]);
  const [archiveTarget, setArchiveTarget] = useState<KnowledgeDocumentDto | null>(null);
  const [notice, setNotice] = useState('');
  const statusRef = useRef<HTMLParagraphElement>(null);
  const load = useCallback((signal: AbortSignal) => knowledgeApi.listDocuments(page, DOCUMENT_PAGE_SIZE, signal, { category, tag }), [page, category, tag]);
  const { data, error, loading, pollingStopped, reload } = useKnowledgeResource(load, hasPendingDocuments);
  const action = useKnowledgeAction();
  const publishing = action.busy && !archiveTarget;
  useEffect(() => {
    if (data && page > 0 && data.page.totalPages > 0 && page >= data.page.totalPages) {
      setFilter({ ...filter, page: data.page.totalPages - 1 }, true);
    }
  }, [data, page, filter, setFilter]);
  const completed = (message: string) => { setNotice(message); setArchiveTarget(null); reload(); };
  const applyTag = (value: string) => {
    const next = value.trim();
    setTagDraft(next);
    if (next !== tag) setFilter({ ...filter, tag: next, page: 0 }, true);
  };
  return <>
    <header className="kb-heading kb-heading-actions"><div><h1>Quản lý tài liệu</h1>
      <p>Tải tài liệu lên, theo dõi xử lý và công bố để trợ lý AI dùng làm nguồn.</p></div>
      <div className="kb-actions"><button onClick={onUpload}>Tải tài liệu lên</button>
        <button className="kb-primary" onClick={onCompose}>Soạn bài mới</button></div></header>
    <form className="kb-filters" onSubmit={event => { event.preventDefault(); applyTag(tagDraft); }}>
      <div><label htmlFor="kb-filter-category">Danh mục</label>
        <select id="kb-filter-category" value={category} onChange={event => setFilter({ ...filter, category: event.target.value, page: 0 }, true)}>
        <option value="">Tất cả danh mục</option>
        {KNOWLEDGE_CATEGORIES.map(item => <option key={item}>{item}</option>)}
        </select></div>
      <div><label htmlFor="kb-filter-tag">Thẻ</label><input id="kb-filter-tag" value={tagDraft} onChange={event => setTagDraft(event.target.value)}
        placeholder="Ví dụ: HDMI" /></div>
      <div className="kb-actions">
        <button type="submit" disabled={tagDraft.trim() === tag}>Lọc theo thẻ</button>
        {(category || tag || tagDraft) && <button type="button" className="kb-link"
          onClick={() => { setTagDraft(''); setFilter({ category: '', tag: '', page: 0 }, true); }}>Xóa bộ lọc</button>}
      </div>
    </form>
    <p ref={statusRef} role="status" tabIndex={-1} className={publishing ? 'kb-caption' : notice ? 'kb-success' : 'sr-only'}>
      {publishing ? 'Đang công bố tài liệu…' : notice}</p>
    {action.error && !archiveTarget && <p className="kb-alert" role="alert">{action.error}</p>}
    {error && <LoadError error={error} onRetry={reload} />}
    {pollingStopped && <PollingNotice onRefresh={reload} />}
    {loading ? <p role="status">Đang tải sổ tài liệu…</p> : data && <div className="kb-ledger">
      <div className="kb-ledger-heading"><span>Danh sách tài liệu</span><span>{data.page.totalElements} tài liệu</span></div>
      <div className="kb-table-scroll"><table>
        <caption className="sr-only">Sổ tài liệu tri thức</caption>
        <thead><tr><th scope="col"><span className="sr-only">Loại tệp</span></th><th scope="col">Tài liệu</th><th scope="col">Tải lên</th>
          <th scope="col">Xử lý</th><th scope="col">Công bố</th><th scope="col"><span className="sr-only">Thao tác</span></th></tr></thead>
        <tbody>{data.data.map(document => <tr key={document.id}>
          <td><span className="kb-file-label">{document.originalFilename.split('.').pop()?.toUpperCase()}</span></td>
          <td><button className="kb-document-title" title={document.title} onClick={() => onOpen(document.id)}>{document.title}</button>
            <div className="kb-ledger-meta">
              <p className="kb-caption">{formatSize(document.sizeBytes)}{document.chunkCount != null && ` · ${document.chunkCount} đoạn`}
                {document.viewCount != null && ` · ${document.viewCount.toLocaleString('vi-VN')} lượt xem`}</p>
              {(document.category || !!document.tags?.length) && <div className="kb-taxonomy">
                {document.category && <span className="kb-category">{document.category}</span>}
                {document.tags?.map(value => <button type="button" className="kb-tag" key={value}
                  aria-pressed={value === tag} onClick={() => applyTag(value)}>{value}</button>)}
              </div>}
              {document.status === 'READY' && !document.published && <span className="kb-awaiting">CHỜ CÔNG BỐ</span>}
            </div></td>
          <td className="kb-caption">{formatTime(document.createdAt)}</td>
          <td><ProcessingStatus document={document} /></td>
          <td><PublicationStatus document={document} /></td>
          <td><div className="kb-row-actions">
            {document.status === 'READY' && !document.published && <button aria-disabled={action.busy}
              onClick={event => {
                if (action.busy) return;
                const trigger = event.currentTarget;
                void action.run(signal => knowledgeApi.publishDocument(document.id, signal), () => {
                  if (trigger.ownerDocument.activeElement === trigger) statusRef.current?.focus();
                  completed('Đã công bố tài liệu.');
                });
              }}>Công bố</button>}
            {document.status === 'READY' && <button className="kb-link" disabled={action.busy}
              onClick={() => { action.clearError(); setArchiveTarget(document); }}>Lưu trữ</button>}
            {document.status === 'FAILED' && <button className="kb-link" onClick={() => onOpen(document.id)}>Xem chi tiết</button>}
            {isProcessing(document) && <span className="kb-caption">Chờ xử lý xong</span>}
            {document.status === 'ARCHIVED' && <span>—</span>}
          </div></td>
        </tr>)}</tbody>
      </table></div>
      {!data.data.length && <p className="kb-empty" role="status">{category || tag
        ? 'Không có tài liệu phù hợp với bộ lọc.' : 'Chưa có tài liệu. Tải lên tài liệu đầu tiên để bắt đầu.'}</p>}
      {data.page.totalElements > 0 && <Pagination page={data.page} onChange={page => setFilter({ ...filter, page }, true)} unit="tài liệu" />}
    </div>}
    {archiveTarget && <ArchiveDialog document={archiveTarget} busy={action.busy} error={action.error}
      onClose={() => { action.clearError(); setArchiveTarget(null); }} onConfirm={() => action.run(signal => knowledgeApi.archiveDocument(archiveTarget.id, signal),
        () => completed('Đã lưu trữ tài liệu. Các trích dẫn trong lịch sử được giữ nguyên.'))} />}
  </>;
}
