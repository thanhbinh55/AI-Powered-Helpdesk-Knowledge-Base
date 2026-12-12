import { useCallback, useEffect, useRef, useState } from 'react';
import { ApiClientError } from '../../lib/apiClient';
import { aiWorkflowApi } from '../../services/aiWorkflowApi';
import type { AISuggestionDto, AISuggestionFeedbackRating, TicketSummaryDto } from '../../types/api';

export type FeedbackStatus = 'saving' | 'error';
export type HistoryStatus = 'idle' | 'loading' | 'error' | 'ready';

export function useTicketSummary(ticketId: string) {
  const [state, setState] = useState<{ id: string; data?: TicketSummaryDto; loading?: boolean; error?: boolean }>();
  const pending = useRef<{ id: string; result: Promise<TicketSummaryDto | undefined> } | null>(null);
  const current = state?.id === ticketId ? state : undefined;

  const generate = (quiet = false) => {
    if (pending.current?.id === ticketId) return pending.current.result;
    setState({ id: ticketId, data: current?.data, loading: true });
    const result = aiWorkflowApi.summarizeTicket(ticketId).then(data => {
      if (pending.current === request) setState({ id: ticketId, data });
      return data;
    }).catch(() => {
      if (pending.current === request) setState({ id: ticketId, data: current?.data, error: !quiet });
      return undefined;
    }).finally(() => {
      if (pending.current === request) pending.current = null;
    });
    const request = { id: ticketId, result };
    pending.current = request;
    return result;
  };

  return { ...current, generate };
}

/** Copilot state for one ticket: history, the attempt on screen, generate (A05) and discard. */
export function useCopilot(ticketId: string) {
  const [history, setHistory] = useState<AISuggestionDto[]>([]);
  const [historyStatus, setHistoryStatus] = useState<HistoryStatus>('idle');
  const [selectedId, setSelectedId] = useState<string>();
  const [isGenerating, setIsGenerating] = useState(false);
  const [generateError, setGenerateError] = useState('');
  const [discarding, setDiscarding] = useState(false);
  const [feedbackStates, setFeedbackStates] = useState<Record<string, FeedbackStatus | undefined>>({});
  const pendingRatings = useRef(new Set<string>());
  // Merge saves confirmed while an older history request was in flight.
  const recentRatings = useRef(new Map<string, AISuggestionFeedbackRating>());
  // A ref, not state: a double click lands before React re-renders the disabled button.
  // Holds the in-flight request's token so a request from a previous ticket cannot clear it.
  const busy = useRef<object | null>(null);
  const activeTicket = useRef(ticketId);
  activeTicket.current = ticketId;
  // Only the latest history request may write: an older list must not erase a newer generate or discard.
  const historyRequest = useRef(0);

  useEffect(() => {
    busy.current = null;
    historyRequest.current++;
    pendingRatings.current = new Set();
    setFeedbackStates({});
    setHistory([]);
    setHistoryStatus('idle');
    setSelectedId(undefined);
    setGenerateError('');
    setIsGenerating(false);
    setDiscarding(false);
  }, [ticketId]);

  const replace = (record: AISuggestionDto) =>
    setHistory(previous => previous.map(item => (item.id === record.id ? record : item)));

  const loadHistory = useCallback(async () => {
    const request = ++historyRequest.current;
    recentRatings.current.clear();
    const isLatest = () => request === historyRequest.current && activeTicket.current === ticketId;
    setHistoryStatus('loading');
    try {
      const records = await aiWorkflowApi.listSuggestionHistory(ticketId);
      if (!isLatest()) return;
      setHistory(records.map(record => recentRatings.current.has(record.id)
        ? { ...record, myFeedback: recentRatings.current.get(record.id) } : record));
      setHistoryStatus('ready');
      return records;
    } catch {
      if (isLatest()) setHistoryStatus('error');
    }
  }, [ticketId]);

  const rate = async (id: string, rating: AISuggestionFeedbackRating) => {
    const pending = pendingRatings.current;
    if (pending.has(id)) return;
    pending.add(id);
    setFeedbackStates(previous => ({ ...previous, [id]: 'saving' }));
    try {
      const saved = await aiWorkflowApi.submitSuggestionFeedback(ticketId, id, rating);
      if (pending !== pendingRatings.current) return;
      recentRatings.current.set(id, saved.rating);
      setHistory(previous => previous.map(item => item.id === id ? { ...item, myFeedback: saved.rating } : item));
      setFeedbackStates(previous => ({ ...previous, [id]: undefined }));
    } catch {
      if (pending === pendingRatings.current) setFeedbackStates(previous => ({ ...previous, [id]: 'error' }));
    } finally {
      pending.delete(id);
    }
  };

  const generate = async () => {
    if (busy.current) return;
    const token = {};
    busy.current = token;
    setIsGenerating(true);
    setGenerateError('');
    try {
      const record = await aiWorkflowApi.generateSuggestion(ticketId);
      if (activeTicket.current !== ticketId) return;
      setHistory(previous => [record, ...previous]);
      setSelectedId(record.id);
      void loadHistory();
    } catch (error) {
      if (activeTicket.current !== ticketId) return;
      setGenerateError(generationMessage(error));
      void loadHistory(); // the backend keeps FAILED attempts in history
    } finally {
      if (busy.current === token) {
        busy.current = null;
        setIsGenerating(false);
      }
    }
  };

  /** Detach an edited draft only after the server confirms this suggestion was discarded. */
  const discard = async (id: string) => {
    if (busy.current) return false;
    const token = {};
    busy.current = token;
    setDiscarding(true);
    try {
      replace(await aiWorkflowApi.discardSuggestion(id));
      void loadHistory();
      return true;
    } catch (error) {
      if (error instanceof ApiClientError && error.code === 'SUGGESTION_NOT_APPLICABLE') {
        const records = await loadHistory();
        return records?.find(record => record.id === id)?.status === 'DISCARDED';
      }
      return false;
    } finally {
      if (busy.current === token) {
        busy.current = null;
        setDiscarding(false);
      }
    }
  };

  const markApplied = (id: string) => {
    setHistory(previous => previous.map(item => (item.id === id ? { ...item, status: 'APPLIED' } : item)));
    void loadHistory();
  };

  const current = history.find(item => item.id === selectedId) ?? history[0];
  return {
    history,
    historyStatus,
    current,
    feedbackStatus: current && feedbackStates[current.id],
    rate,
    isGenerating,
    generateError,
    discarding,
    loadHistory,
    generate,
    discard,
    markApplied,
    select: (id: string) => {
      // Picking a saved attempt replaces the last generate error on screen.
      setGenerateError('');
      setSelectedId(id);
    },
  };
}

function generationMessage(error: unknown) {
  if (!(error instanceof ApiClientError)) {
    return 'Trợ lý AI tạm thời không phản hồi. Bạn vẫn có thể tự soạn và gửi phản hồi.';
  }
  switch (error.code) {
    case 'AI_PROVIDER_TIMEOUT':
      return 'Trợ lý AI phản hồi quá thời gian chờ. Bạn vẫn có thể tự soạn và gửi phản hồi.';
    case 'AI_RATE_LIMITED':
      return 'Trợ lý AI đang bận. Hãy thử lại sau ít phút.';
    case 'TICKET_VERSION_CONFLICT':
      return 'Phiếu vừa có tin nhắn mới. Xem hội thoại rồi tạo lại gợi ý.';
    case 'CONFLICT':
      return 'Nguồn trích dẫn vừa thay đổi. Hãy tạo lại gợi ý.';
    case 'INVALID_TICKET_TRANSITION':
      return 'Phiếu đã đóng.';
    case 'UNAUTHORIZED':
    case 'FORBIDDEN':
    case 'ACCOUNT_DISABLED':
    case 'RESOURCE_NOT_FOUND':
      return 'Bạn không còn quyền dùng Trợ lý AI cho phiếu này.';
    default:
      return 'Trợ lý AI tạm thời không phản hồi. Bạn vẫn có thể tự soạn và gửi phản hồi.';
  }
}
