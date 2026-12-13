import { useCallback, useLayoutEffect, useRef, useState } from 'react';
import { ArrowLeft, Eye, Search, ThumbsDown, ThumbsUp } from 'lucide-react';
import { formatTime } from '../../lib/formatTime';
import { plainText } from '../../lib/plainText';
import { useCursorFeed, useInfiniteScrollSentinel } from '../../lib/useCursorFeed';
import { useHistoryState } from '../../lib/useHistoryState';
import { isArticleUnavailable, knowledgeApi } from '../../services/knowledgeApi';
import { KNOWLEDGE_CATEGORIES, KnowledgeVotesDto, PublicArticleDto } from '../../types/api';
import { KnowledgeMarkdown, LoadError, useKnowledgeAction, useKnowledgeResource } from '../knowledge/knowledgeView';
import './qa.css';

type Category = typeof KNOWLEDGE_CATEGORIES[number];
type View = { query: string; category?: Category; article?: PublicArticleDto; scrollTop?: number; lastOpenedId?: string; pages?: number };
type CreateTicket = (subject: string) => void;

const count = (value: number) => value.toLocaleString('vi-VN');

export function QaView({ onCreateTicket }: { onCreateTicket?: CreateTicket }) {
  const [{ query, category, article, scrollTop = 0, lastOpenedId, pages }, navigate] = useHistoryState<View>('qa', { query: '' });
  const [unavailableIds, setUnavailableIds] = useState(new Set<string>());
  const markUnavailable = useCallback((id: string) => {
    setUnavailableIds(previous => new Set(previous).add(id));
  }, []);
  const pane = useRef<HTMLElement>(null);
  // Staff scroll this pane; customers scroll the whole page.
  const scroller = useCallback(() => pane.current?.closest('.shell:not(.shell-staff)') ?? pane.current, []);
  useLayoutEffect(() => { scroller()?.scrollTo(0, 0); }, [article, category, query, scroller]);
  const restoreListPosition = useCallback((results: HTMLElement | null) => {
    if (!results) return;
    scroller()?.scrollTo(0, scrollTop);
    if (lastOpenedId && document.activeElement === document.body) {
      results.querySelector<HTMLButtonElement>(`[data-document-id="${CSS.escape(lastOpenedId)}"]`)
        ?.focus({ preventScroll: true });
    }
  }, [lastOpenedId, scrollTop, scroller]);
  const search = (next: string, category?: Category) => navigate({ query: next, category });
  const open = (article: PublicArticleDto, pages: number) => {
    navigate({ query, category, scrollTop: scroller()?.scrollTop, lastOpenedId: article.documentId, pages }, true);
    navigate({ query, category, article });
  };
  return <main ref={pane} className="tk tk-customer qa" aria-label="Hỏi đáp" data-ui>
    <div className="tk-container">
      {article ? <QaArticle key={article.documentId} article={article} query={query} onSearch={search}
        onUnavailable={markUnavailable} onCreateTicket={onCreateTicket} />
        : <QaHome key={`${category ?? ''}:${query}`} query={query} category={category} pages={pages} onSearch={search} onOpen={open} unavailableIds={unavailableIds}
          onCreateTicket={onCreateTicket} restoreListPosition={restoreListPosition} getScrollRoot={scroller} />}
    </div>
  </main>;
}

function QaHome({ query, category, pages, onSearch, onOpen, unavailableIds, onCreateTicket, restoreListPosition, getScrollRoot }: {
  query: string; category?: Category; pages?: number; onSearch: (query: string, category?: Category) => void;
  onOpen: (article: PublicArticleDto, pages: number) => void; onCreateTicket?: CreateTicket;
  unavailableIds: Set<string>;
  restoreListPosition: (results: HTMLElement | null) => void;
  getScrollRoot: () => Element | null | undefined;
}) {
  const [draft, setDraft] = useState(query);
  const queryKey = `${category ?? ''}:${query}`;
  const fetchPage = useCallback(
    (cursor: string | undefined, signal: AbortSignal) =>
      knowledgeApi.searchPublicCursor({ query, category, cursor, limit: 10 }, signal),
    [query, category],
  );
  const { items, hasNext, loadedPages, loading, loadingMore, error, loadMoreError, loadMore, retry } =
    useCursorFeed({
      queryKey,
      initialPages: pages,
      fetchPage,
      getId: item => item.documentId,
    });
  const sentinelRef = useInfiniteScrollSentinel({
    enabled: hasNext && !loading && !loadingMore && !loadMoreError && !error,
    onLoadMore: loadMore,
    getRoot: getScrollRoot,
  });
  const articles = items.filter(article => !unavailableIds.has(article.documentId) && (!category || article.category === category));
  const search = (value: string, nextCategory?: Category) => {
    const next = value.trim();
    setDraft(next);
    if (next !== query || nextCategory !== category) onSearch(next, nextCategory);
    else if (error) retry();
  };
  return <>
    <header className="tk-hero qa-hero">
      <h1>Hỏi đáp</h1>
      <form role="search" onSubmit={event => { event.preventDefault(); search(draft); }}>
        <label htmlFor="qa-query" className="sr-only">Tìm bài viết</label>
        <div className="tk-search"><Search size={18} aria-hidden="true" />
          <input id="qa-query" type="search" value={draft} onChange={event => setDraft(event.target.value)}
            placeholder="Ví dụ: TV mất tiếng" /></div>
        <button type="submit">Tìm kiếm</button>
      </form>
      <span className="perforated-edge" aria-hidden="true" />
    </header>
    <div className={onCreateTicket && 'tk-columns'}>
      <div>
        <div className="tk-tabs tk-status-tabs" aria-label="Tìm theo danh mục" role="group">
          <button type="button" aria-pressed={!query} onClick={() => search('')}>Tất cả</button>
          {KNOWLEDGE_CATEGORIES.filter(item => item !== 'Khác').map(item =>
            <button key={item} type="button" aria-pressed={category === item} onClick={() => search(item, item)}>{item}</button>)}
        </div>
        {loading ? <p className="qa-state" role="status">Đang tải bài viết…</p>
          : error ? <LoadError error={query ? 'Không thể tìm bài viết. Vui lòng thử lại.'
            : 'Không thể tải bài viết. Vui lòng thử lại.'} onRetry={retry} />
          : !articles.length ? <p className="qa-state qa-empty" role="status">{query ? 'Không tìm thấy bài viết phù hợp.'
            : 'Hiện chưa có bài viết để bắt đầu. Bạn có thể thử tìm kiếm.'}</p>
          : <section ref={restoreListPosition} aria-labelledby="qa-results-title">
            <h2 id="qa-results-title" className="tk-kicker">{query ? 'Kết quả tìm kiếm' : 'Bài viết để bắt đầu'}</h2>
            <ul className="qa-list">{articles.map(article => <li key={article.documentId}>
              <h3><button className="qa-title" data-document-id={article.documentId} onClick={() => onOpen(article, loadedPages)}>{article.title}</button></h3>
              {article.excerpt && <p>{plainText(article.excerpt)}</p>}
              <div className="qa-row-foot">
                {article.category && <span className="qa-category">{article.category}</span>}
                <Tags tags={article.tags} onSearch={search} />
                {(article.helpfulCount != null || article.viewCount != null) && <div className="qa-counts">
                  {article.helpfulCount != null && <span><ThumbsUp size={14} aria-hidden="true" />{count(article.helpfulCount)} hữu ích</span>}
                  {article.viewCount != null && <span><Eye size={15} aria-hidden="true" />{count(article.viewCount)} lượt xem</span>}
                </div>}
              </div>
            </li>)}</ul>
            <div ref={sentinelRef} className="qa-feed-footer">
              {loadingMore && <p className="qa-feed-status" aria-live="polite">Đang tải thêm bài viết…</p>}
              {loadMoreError && <div className="kb-alert qa-feed-error" role="alert">
                <p>{loadMoreError}</p>
                <button type="button" onClick={loadMore}>Thử lại</button>
              </div>}
              {hasNext && !loadingMore && !loadMoreError && <button type="button" className="qa-load-more" onClick={loadMore}>
                Tải thêm bài viết
              </button>}
              {!hasNext && loadedPages > 1 && articles.length > 0 && <p className="qa-feed-end">
                Đã hiển thị toàn bộ bài viết phù hợp.
              </p>}
            </div>
          </section>}
      </div>
      {onCreateTicket && !loading && <TicketPrompt label="Chưa thấy câu trả lời?" onCreate={() => onCreateTicket(query)} />}
    </div>
  </>;
}

function Tags({ tags, onSearch }: { tags?: string[] | null; onSearch: (query: string) => void }) {
  return tags?.length ? <div className="qa-tags">
    {tags.map(tag => <button key={tag} onClick={() => onSearch(tag)}>{tag}</button>)}
  </div> : null;
}

function TicketPrompt({ label, onCreate }: { label: string; onCreate: () => void }) {
  return <aside className="tk-aside"><section className="tk-note"><h2>{label}</h2>
    <p>Gửi yêu cầu để nhân viên trả lời riêng cho bạn.</p>
    <button className="tk-primary" onClick={onCreate}>Tạo yêu cầu hỗ trợ</button></section></aside>;
}

function QaArticle({ article, query, onSearch, onUnavailable, onCreateTicket }: {
  article: PublicArticleDto; query: string; onSearch: (query: string) => void; onCreateTicket?: CreateTicket;
  onUnavailable: (id: string) => void;
}) {
  const { documentId } = article;
  const load = useCallback(async (signal: AbortSignal) => {
    // Skip the read if the effect was cleaned up before the request could start.
    await Promise.resolve();
    signal.throwIfAborted();
    try {
      return await knowledgeApi.getDocument(documentId, 0, 1, signal);
    } catch (error) {
      if (signal.aborted || !isArticleUnavailable(error)) throw error;
      onUnavailable(documentId);
      return null;
    }
  }, [documentId, onUnavailable]);
  const { data, error, loading, reload } = useKnowledgeResource(load);
  const title = data?.title ?? article.title;
  const updatedAt = data?.updatedAt ?? article.updatedAt;
  const views = data?.viewCount ?? article.viewCount;
  const excerpt = plainText(article.excerpt ?? '').trim();
  const content = data?.content;
  return <>
    <button className="tk-back" onClick={() => window.history.back()}>
      <ArrowLeft size={16} aria-hidden="true" />Quay lại Hỏi đáp
    </button>
    <div className={onCreateTicket && 'tk-columns'}>
      <article className="qa-sheet">
        <header>
          {(data?.category || article.category) && <span className="qa-category">{data?.category || article.category}</span>}
          <h1>{title}</h1>
          {(updatedAt || views != null) && <p>
            {updatedAt && <span>Cập nhật <time dateTime={updatedAt}>{formatTime(updatedAt)}</time></span>}
            {views != null && <span>Đã xem {count(views)} lần</span>}
          </p>}
        </header>
        {data === null ? <p className="qa-state" role="alert">Bài viết không còn khả dụng</p>
          : loading ? <p className="qa-state" role="status">Đang tải bài viết…</p>
          : content == null && !excerpt ? <LoadError error="Không thể mở bài viết. Vui lòng thử lại." onRetry={reload} />
          : <div className="qa-article-body">
            <div className="qa-reading">
              {content == null ? <><p className="qa-excerpt-notice">Hiện chỉ xem được đoạn trích.</p><p>{excerpt}</p></>
                : <div className="kb-markdown"><KnowledgeMarkdown>{content}</KnowledgeMarkdown></div>}
              {error && <LoadError error="Không thể tải toàn văn bài viết." onRetry={reload} />}
              <Tags tags={data?.tags ?? article.tags} onSearch={onSearch} />
            </div>
            <ArticleVotes id={documentId} initial={{
              helpfulCount: data?.helpfulCount ?? article.helpfulCount,
              notHelpfulCount: data?.notHelpfulCount ?? article.notHelpfulCount,
              myVote: data?.myVote === undefined ? article.myVote : data.myVote,
            }} />
          </div>}
      </article>
      {onCreateTicket && !loading && <TicketPrompt label="Vẫn chưa được?" onCreate={() => onCreateTicket(query || title)} />}
    </div>
  </>;
}

function ArticleVotes({ id, initial }: { id: string; initial: KnowledgeVotesDto }) {
  const [votes, setVotes] = useState(initial);
  const action = useKnowledgeAction();
  // Only an answer given now gets stamped, not one that was already there when the article opened.
  const [stamped, setStamped] = useState<boolean | null>(null);
  const rate = (helpful: boolean) => {
    const choice = votes.myVote === helpful ? null : helpful;
    return action.run(signal => choice === null
      ? knowledgeApi.removeFeedback(id, signal)
      : knowledgeApi.sendFeedback(id, choice, signal),
    totals => {
      setStamped(choice);
      setVotes({ ...totals, myVote: totals?.myVote === undefined ? choice : totals.myVote });
    });
  };
  const choices = [
    { helpful: true, label: 'Hữu ích', Icon: ThumbsUp, total: votes.helpfulCount },
    { helpful: false, label: 'Không hữu ích', Icon: ThumbsDown, total: votes.notHelpfulCount },
  ];
  return <div className="qa-votes" role="group" aria-label="Bài viết có hữu ích?">
    <span className="qa-vote-question" aria-hidden="true">Bài viết có hữu ích?</span>
    {choices.map(({ helpful, label, Icon, total }) => {
      const pressed = votes.myVote === helpful;
      const totalId = `qa-vote-total-${helpful}`;
      return <button key={label} aria-label={label} aria-describedby={total != null ? totalId : undefined}
        aria-pressed={pressed} disabled={action.busy}
        className={pressed && stamped === helpful ? 'tk-stamped' : undefined} title={pressed ? `Bỏ phiếu ${label.toLowerCase()}` : undefined}
        onClick={() => rate(helpful)}>
        <Icon size={16} aria-hidden="true" />{label}
        {total != null && <span id={totalId} className="qa-vote-total">{count(total)}</span>}
      </button>;
    })}
    {action.busy && <p className="sr-only" role="status">Đang gửi đánh giá…</p>}
    {action.error && <p className="qa-vote-error" role="alert">Không thể gửi đánh giá. Vui lòng thử lại.</p>}
  </div>;
}
