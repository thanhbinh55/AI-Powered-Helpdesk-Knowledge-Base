import { useCallback, useEffect, useRef, useState } from 'react';
import { ApiClientError } from '../../lib/apiClient';
import { aiWorkflowApi } from '../../services/aiWorkflowApi';
import type { AISuggestionDto } from '../../types/api';

export type HistoryStatus = 'idle' | 'loading' | 'error' | 'ready';

/** Copilot state for one ticket: history, the attempt on screen, generate (A05) and discard. */
export function useCopilot(ticketId: string) {
  const [history, setHistory] = useState<AISuggestionDto[]>([]);
  const [historyStatus, setHistoryStatus] = useState<HistoryStatus>('idle');
  const [selectedId, setSelectedId] = useState<string>();
  const [isGenerating, setIsGenerating] = useState(false);
  const [generateError, setGenerateError] = useState('');
  const [discarding, setDiscarding] = useState(false);
  // A ref, not state: a double click lands before React re-renders the disabled button.
  const busy = useRef(false);
  const activeTicket = useRef(ticketId);
  activeTicket.current = ticketId;

  useEffect(() => {
    setHistory([]);
    setHistoryStatus('idle');
    setSelectedId(undefined);
    setGenerateError('');
  }, [ticketId]);

  const replace = (record: AISuggestionDto) =>
    setHistory(previous => previous.map(item => (item.id === record.id ? record : item)));

  const loadHistory = useCallback(async () => {
    setHistoryStatus('loading');
    try {
      const records = await aiWorkflowApi.listSuggestionHistory(ticketId);
      if (activeTicket.current !== ticketId) return;
      setHistory(records);
      setHistoryStatus('ready');
    } catch {
      if (activeTicket.current === ticketId) setHistoryStatus('error');
    }
  }, [ticketId]);

  const generate = async () => {
    if (busy.current) return;
    busy.current = true;
    setIsGenerating(true);
    setGenerateError('');
    try {
      const record = await aiWorkflowApi.generateSuggestion(ticketId);
      if (activeTicket.current !== ticketId) return;
      setHistory(previous => [record, ...previous]);
      setSelectedId(record.id);
    } catch (error) {
      if (activeTicket.current !== ticketId) return;
      setGenerateError(generationMessage(error));
      void loadHistory(); // the backend keeps FAILED attempts in history
    } finally {
      busy.current = false;
      setIsGenerating(false);
    }
  };

  /** Resolves true when the suggestion ends up DISCARDED or otherwise no longer usable. */
  const discard = async (id: string) => {
    if (busy.current) return false;
    busy.current = true;
    setDiscarding(true);
    try {
      replace(await aiWorkflowApi.discardSuggestion(id));
      return true;
    } catch (error) {
      if (error instanceof ApiClientError && error.code === 'SUGGESTION_NOT_APPLICABLE') {
        void loadHistory();
        return true;
      }
      return false;
    } finally {
      busy.current = false;
      setDiscarding(false);
    }
  };

  const markApplied = (id: string) =>
    setHistory(previous => previous.map(item => (item.id === id ? { ...item, status: 'APPLIED' } : item)));

  return {
    history,
    historyStatus,
    current: history.find(item => item.id === selectedId) ?? history[0],
    isGenerating,
    generateError,
    discarding,
    loadHistory,
    generate,
    discard,
    markApplied,
    select: setSelectedId,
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
