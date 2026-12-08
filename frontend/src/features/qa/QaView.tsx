import { useCallback, useState } from 'react';
import { ArrowDown, ArrowLeft, ArrowUp, Search } from 'lucide-react';
import { formatTime } from '../../lib/formatTime';
import { plainText } from '../../lib/plainText';
import { useHistoryState } from '../../lib/useHistoryState';
import { knowledgeApi } from '../../services/knowledgeApi';
import { KNOWLEDGE_CATEGORIES, KnowledgeVotesDto, PublicArticleDto } from '../../types/api';
import { KnowledgeMarkdown, LoadError, useKnowledgeAction, useKnowledgeResource } from '../knowledge/knowledgeView';
import './qa.css';

type View = { query: string; article?: PublicArticleDto };
type CreateTicket = (subject: string) => void;

const count = (value: number) => value.toLocaleString('vi-VN');

export function QaView({ onCreateTicket }: { onCreateTicket?: CreateTicket }) {
  const [{ query, article }, navigate] = useHistoryState<View>('qa', { query: '' });
  const search = (next: string) => navigate({ query: next });
  return <main className="tk tk-customer qa" aria-label="Hỏi đáp" data-ui>
    <div className="tk-container">
      {article ? <QaArticle key={article.documentId} article={article} query={query} onSearch={search} onCreateTicket={onCreateTicket} />
        : <QaHome key={query} query={query} onSearch={search} onOpen={article => navigate({ query, article })} onCreateTicket={onCreateTicket} />}
    </div>
  </main>;
}

function QaHome({ query, onSearch, onOpen, onCreateTicket }: {
  query: string; onSearch: (query: string) => void; onOpen: (article: PublicArticleDto) => void; onCreateTicket?: CreateTicket;
}) {
  const [draft, setDraft] = useState(query);
  const load = useCallback((signal: AbortSignal) => knowledgeApi.searchPublic(query, 20, signal), [query]);
  const { data, error, loading, reload } = useKnowledgeResource(load);
  const search = (value: string) => {
    const next = value.trim();
    setDraft(next);
    if (next !== query) onSearch(next);
    else if (error) reload();
  };
  return <>
    <header className="qa-search">
      <h1>Hỏi đáp</h1>
      <p>Tìm hướng dẫn về sản phẩm, bảo hành và đổi trả.</p>
      <form onSubmit={event => { event.preventDefault(); search(draft); }}>
        <label htmlFor="qa-query">Tìm bài viết</label>
        <div className="qa-search-controls">
          <input id="qa-query" type="search" value={draft} onChange={event => setDraft(event.target.value)}
            placeholder="Ví dụ: đổi trả TV" />
          <button className="qa-primary" type="submit"><Search size={17} aria-hidden="true" />Tìm kiếm</button>
        </div>
      </form>
      <div className="qa-categories" aria-label="Tìm theo danh mục" role="group">
        {KNOWLEDGE_CATEGORIES.filter(category => category !== 'Khác').map(category =>
          <button key={category} type="button" aria-pressed={query === category} onClick={() => search(category)}>{category}</button>)}
      </div>
    </header>
    {loading ? <p className="qa-state" role="status">Đang tải bài viết…</p>
      : error && query ? <LoadError error="Không thể tìm bài viết. Vui lòng thử lại." onRetry={reload} />
      : !data?.length && !query ? <p className="qa-state" role="status">Hiện chưa có bài viết để bắt đầu. Bạn có thể thử tìm kiếm.</p>
      : <>
        <section className="qa-results" aria-labelledby="qa-results-title">
          <h2 id="qa-results-title">{query ? 'Kết quả tìm kiếm' : 'Bài viết để bắt đầu'}</h2>
          {data?.length ? <ul className="qa-list">{data.map(article => <li key={article.documentId} className="qa-result">
            {(article.helpfulCount != null || article.viewCount != null) && <div className="qa-counts">
              {article.helpfulCount != null && <span><strong>{count(article.helpfulCount)}</strong> hữu ích</span>}
              {article.viewCount != null && <span><strong>{count(article.viewCount)}</strong> lượt xem</span>}
            </div>}
            <div className="qa-result-body">
              <h3><button className="qa-text-button" onClick={() => onOpen(article)}>{article.title}</button></h3>
              {article.excerpt && <p className="qa-excerpt">{plainText(article.excerpt)}</p>}
              <ArticleMeta article={article} onSearch={search}>
                {article.updatedAt && <span>Cập nhật <time dateTime={article.updatedAt}>{formatTime(article.updatedAt)}</time></span>}
              </ArticleMeta>
            </div>
          </li>)}</ul> : <p className="qa-state" role="status">Không tìm thấy bài viết phù hợp.</p>}
        </section>
        {onCreateTicket && <TicketPrompt label="Chưa thấy câu trả lời?" onCreate={() => onCreateTicket(query)} />}
      </>}
  </>;
}

function ArticleMeta({ article, onSearch, children }: {
  article: Pick<PublicArticleDto, 'category' | 'tags'>; onSearch: (query: string) => void; children?: React.ReactNode;
}) {
  if (!article.category && !article.tags?.length && !children) return null;
  return <div className="qa-meta">
    {article.category && <span className="qa-category">{article.category}</span>}
    {article.tags?.map(tag => <button key={tag} className="qa-tag" onClick={() => onSearch(tag)}>{tag}</button>)}
    {children}
  </div>;
}

function TicketPrompt({ label, onCreate }: { label: string; onCreate: () => void }) {
  return <footer className="qa-support"><strong>{label}</strong>
    <button className="qa-primary" onClick={onCreate}>Tạo yêu cầu hỗ trợ</button></footer>;
}

function QaArticle({ article, query, onSearch, onCreateTicket }: {
  article: PublicArticleDto; query: string; onSearch: (query: string) => void; onCreateTicket?: CreateTicket;
}) {
  const { documentId } = article;
  const load = useCallback(async (signal: AbortSignal) => {
    // Skip the read if the effect was cleaned up before the request could start.
    await Promise.resolve();
    signal.throwIfAborted();
    return knowledgeApi.getDocument(documentId, 0, 1, signal);
  }, [documentId]);
  const { data, loading, reload } = useKnowledgeResource(load);
  const title = data?.title ?? article.title;
  const updatedAt = data?.updatedAt ?? article.updatedAt;
  const views = data?.viewCount ?? article.viewCount;
  const excerpt = plainText(article.excerpt ?? '').trim();
  const content = data?.content;
  return <>
    <button className="qa-text-button qa-back" onClick={() => window.history.back()}>
      <ArrowLeft size={16} aria-hidden="true" />Quay lại Hỏi đáp
    </button>
    <article className="qa-sheet">
      <header>
        <h1>{title}</h1>
        {(updatedAt || views != null) && <p className="qa-meta">
          {updatedAt && <span>Cập nhật <time dateTime={updatedAt}>{formatTime(updatedAt)}</time></span>}
          {views != null && <span>Đã xem {count(views)} lần</span>}
        </p>}
      </header>
      {loading ? <p className="qa-state" role="status">Đang tải bài viết…</p>
        : content == null && !excerpt ? <LoadError error="Không thể mở bài viết. Vui lòng thử lại." onRetry={reload} />
        : <div className="qa-article-body">
          <ArticleVotes id={documentId} initial={{
            helpfulCount: data?.helpfulCount ?? article.helpfulCount,
            notHelpfulCount: data?.notHelpfulCount ?? article.notHelpfulCount,
            myVote: data?.myVote === undefined ? article.myVote : data.myVote,
          }} />
          <div className="qa-reading">
            {content == null ? <><p className="qa-excerpt-notice">Hiện chỉ xem được đoạn trích.</p><p>{excerpt}</p></>
              : <div className="kb-markdown"><KnowledgeMarkdown>{content}</KnowledgeMarkdown></div>}
            <ArticleMeta article={{ category: data?.category === undefined ? article.category : data.category,
              tags: data?.tags ?? article.tags }} onSearch={onSearch} />
          </div>
        </div>}
    </article>
    {onCreateTicket && !loading && <TicketPrompt label="Vẫn chưa được?" onCreate={() => onCreateTicket(query || title)} />}
  </>;
}

function ArticleVotes({ id, initial }: { id: string; initial: KnowledgeVotesDto }) {
  const [votes, setVotes] = useState(initial);
  const action = useKnowledgeAction();
  const rate = (helpful: boolean) => action.run(signal => knowledgeApi.sendFeedback(id, helpful, signal),
    totals => setVotes({ ...totals, myVote: totals?.myVote === undefined ? helpful : totals.myVote }));
  return <div className="qa-votes" role="group" aria-labelledby="qa-vote-label">
    <span id="qa-vote-label">Bài viết có hữu ích?</span>
    <div className="qa-vote-controls">
      <button aria-label="Hữu ích" aria-pressed={votes.myVote === true} disabled={action.busy}
        onClick={() => votes.myVote !== true && rate(true)}><ArrowUp size={19} aria-hidden="true" /></button>
      {votes.helpfulCount != null && votes.notHelpfulCount != null &&
        <output aria-label="Điểm hữu ích">{count(votes.helpfulCount - votes.notHelpfulCount)}</output>}
      <button aria-label="Không hữu ích" aria-pressed={votes.myVote === false} disabled={action.busy}
        onClick={() => votes.myVote !== false && rate(false)}><ArrowDown size={19} aria-hidden="true" /></button>
    </div>
    {action.busy && <p role="status">Đang gửi đánh giá…</p>}
    {action.error && <p className="qa-vote-error" role="alert">Không thể gửi đánh giá. Vui lòng thử lại.</p>}
  </div>;
}
