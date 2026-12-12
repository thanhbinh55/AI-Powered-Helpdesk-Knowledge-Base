import { useCallback, useEffect, useRef, useState } from 'react';
import { CursorPageResponse } from '../types/api';

const errorMessage = (error: unknown) =>
  error instanceof Error && error.message ? error.message : 'Không thể tải dữ liệu. Vui lòng thử lại.';

// shortcut: a quiet refresh re-reads every loaded page; refresh only the first page if deep scrolling makes it costly.
const REFRESH_MS = 15_000;

export interface UseCursorFeedOptions<T> {
  queryKey: string;
  enabled?: boolean;
  revision?: number;
  /** Re-read the loaded pages quietly while the tab is visible. */
  live?: boolean;
  /** Pages to load on mount, so returning to a list brings back what was on screen. */
  initialPages?: number;
  fetchPage: (cursor: string | undefined, signal: AbortSignal) => Promise<CursorPageResponse<T>>;
  getId: (item: T) => string;
}

interface FeedSnapshot<T> {
  queryKey: string;
  items: T[];
  hasNext: boolean;
  nextCursor?: string | null;
  totalElements?: number | null;
  loadedPages: number;
}

export function useCursorFeed<T>({
  queryKey,
  enabled = true,
  revision = 0,
  live = false,
  initialPages = 1,
  fetchPage,
  getId,
}: UseCursorFeedOptions<T>) {
  const [snapshot, setSnapshot] = useState<FeedSnapshot<T>>();
  const [loading, setLoading] = useState(enabled);
  const [loadingMore, setLoadingMore] = useState(false);
  const [error, setError] = useState('');
  const [loadMoreError, setLoadMoreError] = useState('');
  const [retryToken, setRetryToken] = useState(0);

  const snapshotRef = useRef(snapshot);
  snapshotRef.current = snapshot;
  const fetchPageRef = useRef(fetchPage);
  fetchPageRef.current = fetchPage;
  const getIdRef = useRef(getId);
  getIdRef.current = getId;

  const generationRef = useRef(0);
  const moreControllerRef = useRef<AbortController | null>(null);
  const queryKeyRef = useRef(queryKey);
  queryKeyRef.current = queryKey;
  const enabledRef = useRef(enabled);
  enabledRef.current = enabled;

  const [tick, setTick] = useState(0);
  const tickRef = useRef(tick);
  const busyRef = useRef(false);
  useEffect(() => {
    if (!live || !enabled) return;
    const refresh = () => {
      if (!document.hidden && !busyRef.current && !moreControllerRef.current) setTick(value => value + 1);
    };
    const timer = setInterval(refresh, REFRESH_MS);
    document.addEventListener('visibilitychange', refresh);
    return () => {
      clearInterval(timer);
      document.removeEventListener('visibilitychange', refresh);
    };
  }, [live, enabled]);

  useEffect(() => {
    // A timer or tab-focus refresh keeps the rows usable and ignores a failed read.
    const quiet = tick !== tickRef.current;
    tickRef.current = tick;
    moreControllerRef.current?.abort();
    moreControllerRef.current = null;
    setLoadingMore(false);
    if (!quiet) setLoadMoreError('');

    if (!enabled) {
      setLoading(false);
      return;
    }

    const generation = ++generationRef.current;
    const controller = new AbortController();
    if (!quiet) {
      setLoading(true);
      setError('');
    }
    busyRef.current = true;

    const previous = snapshotRef.current;
    const pagesToRefresh = previous && previous.queryKey === queryKey ? Math.max(1, previous.loadedPages) : initialPages;

    (async () => {
      try {
        // Skip the read if the effect was cleaned up before the request could start.
        await Promise.resolve();
        if (controller.signal.aborted) return;
        const merged: T[] = [];
        const seen = new Set<string>();
        let cursor: string | undefined;
        let hasNext = false;
        let totalElements: number | null | undefined;
        let loadedPages = 0;

        for (let pageIndex = 0; pageIndex < pagesToRefresh; pageIndex++) {
          const response = await fetchPageRef.current(cursor, controller.signal);
          if (controller.signal.aborted || generationRef.current !== generation) return;
          if (pageIndex === 0) totalElements = response.page.totalElements;
          for (const item of response.data) {
            const id = getIdRef.current(item);
            if (!seen.has(id)) {
              seen.add(id);
              merged.push(item);
            }
          }
          loadedPages++;
          hasNext = Boolean(response.page.hasNext && response.page.nextCursor);
          cursor = response.page.nextCursor ?? undefined;
          if (!hasNext || !cursor) break;
        }

        if (controller.signal.aborted || generationRef.current !== generation) return;
        busyRef.current = false;
        // A page appended during a quiet refresh is newer than what was just read.
        if (quiet && (moreControllerRef.current || snapshotRef.current !== previous)) return;
        const nextSnapshot: FeedSnapshot<T> = {
          queryKey,
          items: merged,
          hasNext,
          nextCursor: hasNext ? cursor : null,
          totalElements,
          loadedPages,
        };
        snapshotRef.current = nextSnapshot;
        setSnapshot(nextSnapshot);
        setError('');
        setLoading(false);
      } catch (failure) {
        if (controller.signal.aborted || generationRef.current !== generation) return;
        busyRef.current = false;
        if (quiet) return;
        setError(errorMessage(failure));
        setLoading(false);
      }
    })();

    return () => {
      controller.abort();
      moreControllerRef.current?.abort();
    };
  }, [queryKey, enabled, revision, retryToken, tick]);

  const loadMore = useCallback(() => {
    const current = snapshotRef.current;
    if (
      !enabledRef.current
      || loading
      || moreControllerRef.current
      || !current
      || current.queryKey !== queryKeyRef.current
      || !current.hasNext
      || !current.nextCursor
    ) {
      return;
    }

    const generation = generationRef.current;
    const targetKey = current.queryKey;
    const controller = new AbortController();
    moreControllerRef.current = controller;
    setLoadingMore(true);
    setLoadMoreError('');

    void (async () => {
      try {
        const response = await fetchPageRef.current(current.nextCursor!, controller.signal);
        if (controller.signal.aborted || generationRef.current !== generation) return;
        const latest = snapshotRef.current;
        if (!latest || latest.queryKey !== targetKey) return;

        const seen = new Set(latest.items.map(item => getIdRef.current(item)));
        const appended = response.data.filter(item => {
          const id = getIdRef.current(item);
          if (seen.has(id)) return false;
          seen.add(id);
          return true;
        });
        const hasNext = Boolean(response.page.hasNext && response.page.nextCursor);
        const nextSnapshot: FeedSnapshot<T> = {
          queryKey: targetKey,
          items: [...latest.items, ...appended],
          hasNext,
          nextCursor: hasNext ? response.page.nextCursor : null,
          totalElements: latest.totalElements ?? response.page.totalElements,
          loadedPages: latest.loadedPages + 1,
        };
        snapshotRef.current = nextSnapshot;
        setSnapshot(nextSnapshot);
      } catch (failure) {
        if (!controller.signal.aborted && generationRef.current === generation) {
          setLoadMoreError(errorMessage(failure));
        }
      } finally {
        if (moreControllerRef.current === controller) {
          moreControllerRef.current = null;
        }
        if (!controller.signal.aborted && generationRef.current === generation) {
          setLoadingMore(false);
        }
      }
    })();
  }, [loading]);

  const retry = useCallback(() => setRetryToken(value => value + 1), []);

  const currentForKey = snapshot?.queryKey === queryKey;
  return {
    items: snapshot?.items ?? [],
    hasNext: currentForKey ? Boolean(snapshot?.hasNext) : false,
    totalElements: currentForKey ? (snapshot?.totalElements ?? snapshot?.items.length ?? 0) : 0,
    loadedPages: currentForKey ? (snapshot?.loadedPages ?? 0) : 0,
    resolvedQueryKey: snapshot?.queryKey,
    loading,
    loadingMore,
    error,
    loadMoreError,
    isCurrent: !loading && !error && currentForKey,
    loadMore,
    retry,
  };
}

export function useInfiniteScrollSentinel({
  enabled,
  onLoadMore,
  getRoot,
}: {
  enabled: boolean;
  onLoadMore: () => void;
  getRoot?: () => Element | null | undefined;
}) {
  const sentinelRef = useRef<HTMLDivElement>(null);
  const onLoadMoreRef = useRef(onLoadMore);
  onLoadMoreRef.current = onLoadMore;

  useEffect(() => {
    if (!enabled) return;
    const target = sentinelRef.current;
    if (!target || typeof IntersectionObserver === 'undefined') return;
    const root = getRoot?.() ?? null;
    const observer = new IntersectionObserver(
      entries => {
        if (entries.some(entry => entry.isIntersecting)) {
          onLoadMoreRef.current();
        }
      },
      { root: root instanceof Element ? root : null, rootMargin: '240px 0px' },
    );
    observer.observe(target);
    return () => observer.disconnect();
  }, [enabled, getRoot]);

  return sentinelRef;
}
