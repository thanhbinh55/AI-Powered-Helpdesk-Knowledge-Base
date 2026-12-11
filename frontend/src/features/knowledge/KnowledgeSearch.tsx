import { FormEvent, useCallback, useEffect, useRef, useState } from 'react';
import { Search } from 'lucide-react';
import { vietnameseValidation } from '../../lib/vietnameseValidation';
import { plainText } from '../../lib/plainText';
import { knowledgeApi } from '../../services/knowledgeApi';
import { DocumentCard, LoadError, useKnowledgeResource } from './knowledgeView';

const commonWords = new Set(['bị', 'cho', 'có', 'của', 'các', 'đã', 'để', 'khi', 'không', 'là', 'một',
  'này', 'nếu', 'những', 'nào', 'thì', 'trong', 'tôi', 'và', 'với', 'được']);

/** Renders matched text as React nodes so source content never becomes executable HTML. */
function Highlight({ text, query }: { text: string; query: string }) {
  const words = [...new Set(query.normalize().toLocaleLowerCase('vi').match(/[\p{L}\p{N}][\p{L}\p{M}\p{N}]*/gu))]
    .filter(word => !commonWords.has(word) && [...word].filter(letter => !/\p{M}/u.test(letter)).length > 1)
    .slice(0, 20);
  if (!words.length) return <>{text}</>;
  const pattern = new RegExp(`(?<![\\p{L}\\p{M}\\p{N}])(${words.join('|')})(?![\\p{L}\\p{M}\\p{N}])`, 'giu');
  return <>{text.normalize().split(pattern).map((part, index) => index % 2 ? <strong key={index}>{part}</strong> : part)}</>;
}

const examples = ['Đổi trả TV trong 7 ngày', 'TV không lên nguồn', 'Máy giặt báo lỗi 5C', 'Điện thoại sạc chậm'];

/** K01/K02 keeps the server's result order and lists only documents returned by this query. */
export function KnowledgeSearch({ query, autoFocus, onSearch, onOpen }: {
  query: string; autoFocus: boolean; onSearch: (query: string) => void; onOpen: (id: string, chunkIndex: number, chunkId: string) => void;
}) {
  const [draft, setDraft] = useState(query);
  const input = useRef<HTMLInputElement>(null);
  useEffect(() => setDraft(query), [query]);
  const load = useCallback((signal: AbortSignal) => query
    ? knowledgeApi.searchPublished(query, 10, signal) : Promise.resolve([]), [query]);
  const { data, error, loading, reload } = useKnowledgeResource(load);
  const documents = [...new Map(data?.map(chunk => [chunk.documentId, chunk])).values()];
  const search = (next: string) => {
    if (next !== query) onSearch(next);
    else if (!loading) reload();
  };
  const submit = (event: FormEvent) => {
    event.preventDefault();
    if (!draft.trim()) return;
    search(draft.trim());
  };
  const tryExamples = <div className="kb-examples">{examples.map(example =>
    <button key={example} type="button" onClick={() => { setDraft(example); input.current?.focus(); search(example); }}>{example}</button>)}</div>;
  return <div className="kb-search-layout">
    <div><header className="kb-heading"><h1>Kho chính sách</h1>
      <p>Tìm trong các tài liệu đã công bố. Trợ lý AI chỉ trích dẫn từ những tài liệu này.</p></header>
      <form {...vietnameseValidation} className="kb-search-form" onSubmit={submit}>
        <label className="kb-search-input"><Search size={20} /><span className="sr-only">Câu hỏi hoặc từ khóa</span>
          <input ref={input} autoFocus={autoFocus} value={draft} maxLength={4000} onChange={event => setDraft(event.target.value)}
            placeholder="Nhập câu hỏi hoặc từ khóa" required /></label>
        <button className="kb-primary" disabled={!draft.trim()} aria-disabled={loading && draft.trim() === query || undefined}
          type="submit">Tìm kiếm</button>
      </form>
      {error ? <LoadError error={error} onRetry={reload} /> : loading && query ? <p role="status">Đang tìm kiếm…</p>
        : !query ? <div className="kb-empty"><h2>Bạn cần tra cứu điều gì?</h2>
          <p>Nhập câu hỏi như cách khách hàng hỏi, hoặc thử một câu mẫu.</p>{tryExamples}</div>
        : !data?.length ? <div className="kb-empty" role="status"><h2>Không có kết quả phù hợp</h2>
          <p>Kho tìm theo ý nghĩa của câu hỏi. Hãy thử diễn đạt khác hoặc mô tả cụ thể hơn.</p>{tryExamples}</div>
        : <><p className="kb-caption" role="status">{data.length} đoạn phù hợp trong {documents.length} tài liệu</p>
          <div className="kb-cards">{data.map(chunk => <DocumentCard key={chunk.chunkId} number={chunk.chunkIndex + 1} pageNumber={chunk.pageNumber}>
            <h2>{chunk.documentTitle}</h2><p className="kb-caption">Đã công bố · Độ phù hợp {Math.round(chunk.similarityScore * 100)}%</p>
            {(chunk.category || !!chunk.tags?.length) && <div className="kb-taxonomy">
              {chunk.category && <span className="kb-category">{chunk.category}</span>}
              {chunk.tags?.map(tag => <span className="kb-tag" key={tag}>{tag}</span>)}
            </div>}
            <p className="kb-excerpt"><Highlight text={plainText(chunk.excerpt)} query={query} /></p>
            <button className="kb-link" onClick={() => onOpen(chunk.documentId, chunk.chunkIndex, chunk.chunkId)}>Đọc tài liệu</button>
          </DocumentCard>)}</div></>}
    </div>
    <aside>{documents.length > 0 && <div className="kb-side-panel"><h2>Tài liệu trong kết quả</h2>
      {documents.map(document => <button key={document.documentId}
        onClick={() => onOpen(document.documentId, document.chunkIndex, document.chunkId)}>{document.documentTitle}</button>)}</div>}
      <div className="kb-note"><h2>Lưu ý phiên bản</h2><p>Tài liệu đã lưu trữ không xuất hiện trong kết quả và gợi ý AI mới.
        Các trích dẫn trong lịch sử vẫn được giữ lại.</p></div>
    </aside>
  </div>;
}
