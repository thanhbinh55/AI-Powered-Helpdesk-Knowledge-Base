import { useEffect, useId, useRef } from 'react';
import { ArrowLeft, CircleAlert, Paperclip, ThumbsDown, ThumbsUp, X } from 'lucide-react';
import { formatTime } from '../../../lib/formatTime';
import type { AISuggestionCitationDto, AISuggestionDto, AISuggestionFeedbackRating, AISuggestionStatus } from '../../../types/api';
import type { FeedbackStatus, HistoryStatus, useTicketSummary } from '../useCopilot';
import './copilot.css';

const statusLabels: Record<AISuggestionStatus, string> = {
  GENERATED: 'Sẵn sàng',
  APPLIED: 'Đã sử dụng',
  DISCARDED: 'Đã bỏ',
  INSUFFICIENT_EVIDENCE: 'Thiếu căn cứ',
  FAILED: 'Tạo thất bại',
};

const feedbackLabels = { HELPFUL: 'Hữu ích', NOT_HELPFUL: 'Không hữu ích' };

export type CopilotView = 'suggestion' | 'history' | null;

interface AISuggestionCardProps {
  id: string;
  isDesktop: boolean;
  view: CopilotView;
  current?: AISuggestionDto;
  history: AISuggestionDto[];
  historyStatus: HistoryStatus;
  summary: ReturnType<typeof useTicketSummary>;
  isGenerating: boolean;
  generateError: string;
  discarding: boolean;
  canGenerate: boolean;
  canRateFeedback: boolean;
  feedbackStatus?: FeedbackStatus;
  onRate: (id: string, rating: AISuggestionFeedbackRating) => void;
  readOnly: boolean;
  ticketNumber: string;
  discardStep: 'confirm' | 'error' | null;
  onClose: () => void;
  onToggleHistory: () => void;
  onReloadHistory: () => void;
  onSelect: (id: string) => void;
  onGenerate: () => void;
  onInsert?: () => void;
  onDiscard: () => void;
  onConfirmDiscard: () => void;
  onCancelDiscard: () => void;
  onContinueManually: () => void;
  onViewCitation: (citation: AISuggestionCitationDto, suggestionId: string) => void;
}

/** Copilot panel: A03 draft + citations, A05 generating, A-AIError, A-DiscardConfirm and A11 history. */
export function AISuggestionCard({
  id, isDesktop, view, current, history, historyStatus, summary, isGenerating, generateError, discarding, canGenerate, readOnly,
  canRateFeedback, feedbackStatus, onRate,
  ticketNumber, discardStep, onClose, onToggleHistory, onReloadHistory, onSelect, onGenerate, onInsert, onDiscard,
  onConfirmDiscard, onCancelDiscard, onContinueManually, onViewCitation,
}: AISuggestionCardProps) {
  const dialogRef = useRef<HTMLDialogElement>(null);
  const titleId = useId();
  const titleRef = useRef<HTMLHeadingElement>(null);
  const discardTitleRef = useRef<HTMLHeadingElement>(null);
  const isOpen = view !== null;

  useEffect(() => {
    const dialog = dialogRef.current;
    if (!dialog || !isOpen) return;
    if (isDesktop) dialog.show();
    else dialog.showModal();
    return () => dialog.close();
  }, [isDesktop, isOpen]);

  useEffect(() => {
    if (!isDesktop || !isOpen || discarding) return;
    const dismissOnEscape = (event: KeyboardEvent) => {
      const dialog = dialogRef.current;
      if (event.key !== 'Escape' || event.defaultPrevented || !dialog?.open ||
          dialog.closest('[hidden]') || document.querySelector('dialog:modal')) return;
      event.preventDefault();
      onClose();
    };
    window.addEventListener('keydown', dismissOnEscape);
    return () => window.removeEventListener('keydown', dismissOnEscape);
  }, [isDesktop, isOpen, discarding, onClose]);

  // A panel that is open from the start must not take the focus.
  const shownView = useRef(view);
  useEffect(() => {
    if (view && view !== shownView.current) titleRef.current?.focus();
    shownView.current = view;
  }, [view]);

  useEffect(() => {
    if (!discardStep) return;
    discardTitleRef.current?.focus();
    discardTitleRef.current?.parentElement?.scrollIntoView({ block: 'end' });
  }, [discardStep]);

  const saving = feedbackStatus === 'saving';
  const isHistory = view === 'history';
  const failed = !!generateError || current?.status === 'FAILED';
  const ready = !failed && current?.status === 'GENERATED';
  const showDraft = !failed && current?.suggestedText != null;
  const title = isHistory ? 'Lịch sử gợi ý AI' : 'Trợ lý AI';
  const resultLabel = isGenerating ? 'Đang tạo gợi ý'
    : ready ? 'Gợi ý · cần kiểm tra'
    : failed ? 'Gợi ý · lỗi'
    : current ? statusLabels[current.status] : 'Chưa tạo gợi ý';

  return (
    <dialog
      id={id}
      ref={dialogRef}
      className={`copilot-surface copilot-panel ${isHistory ? 'copilot-history' : ''}`}
      aria-labelledby={titleId}
      onCancel={event => {
        event.preventDefault();
        if (!discarding) onClose();
      }}
      onClick={event => {
        if (discarding || event.target !== event.currentTarget) return;
        const bounds = event.currentTarget.getBoundingClientRect();
        if (event.clientX < bounds.left || event.clientX > bounds.right ||
            event.clientY < bounds.top || event.clientY > bounds.bottom) onClose();
      }}
    >
      {isOpen && (
        <div className="flex flex-col gap-3">
          <header className={`relative flex min-h-6 gap-2 pr-11 ${isHistory ? 'flex-col items-start' : 'items-center'}`}>
            {isHistory && (
              <button type="button" className="copilot-link copilot-back" onClick={onToggleHistory}>
                <ArrowLeft size={14} aria-hidden="true" /> Quay lại trợ lý
              </button>
            )}
            <h2 id={titleId} ref={titleRef} tabIndex={-1} className="flex-1 text-base font-semibold leading-6">{title}</h2>
            <button type="button" className={`copilot-icon copilot-close absolute right-0 ${isHistory ? 'top-0' : 'top-1/2 -translate-y-1/2'}`} aria-label="Đóng trợ lý AI" onClick={onClose} disabled={discarding}>
              <X size={18} />
            </button>
          </header>

          {isHistory ? (
            <>
              <p className="copilot-muted text-[13px]">{ticketNumber} · Các lần tạo đã lưu</p>
              {historyStatus === 'loading' ? (
                <div className="copilot-frame" role="status">
                  Đang tải lịch sử gợi ý…
                  <div className="copilot-skeleton" aria-hidden="true"><i /><i /><i /></div>
                </div>
              ) : historyStatus === 'error' ? (
                <div className="copilot-frame copilot-error">
                  <p role="alert" className="flex items-center gap-1"><CircleAlert size={16} /> Chưa tải được lịch sử gợi ý.</p>
                  <button type="button" className="copilot-link" onClick={() => { titleRef.current?.focus(); onReloadHistory(); }}>Thử lại</button>
                </div>
              ) : history.length === 0 ? (
                <p className="copilot-frame copilot-muted">Chưa có lịch sử gợi ý.</p>
              ) : (
                <ul className="space-y-2">
                  {history.map(record => (
                    <li key={record.id}>
                      <button
                        type="button"
                        className="copilot-frame copilot-history-row w-full text-left"
                        onClick={() => onSelect(record.id)}
                      >
                        <span className="copilot-history-status block font-semibold" data-status={record.status}>
                          {statusLabels[record.status]}
                        </span>
                        <span className="copilot-muted block text-[13px]">
                          <time dateTime={record.createdAt}>{formatTime(record.createdAt)}</time>
                        </span>
                        <span className="copilot-muted block break-words text-[13px]">
                          Người yêu cầu: {record.requesterName ?? 'Không rõ'}
                        </span>
                        {canRateFeedback && record.myFeedback && (
                          <span className="copilot-muted block text-[13px]">Đã đánh giá: {feedbackLabels[record.myFeedback]}</span>
                        )}
                        <span className="block text-[13px]">
                          {record.suggestedText != null ? `${record.citations.length} nguồn`
                            : record.status === 'INSUFFICIENT_EVIDENCE' ? 'Không có câu trả lời phù hợp'
                            : 'Chưa tạo được gợi ý'}
                        </span>
                      </button>
                    </li>
                  ))}
                </ul>
              )}
            </>
          ) : (
            <>
              {(!readOnly || summary.data) && (
                <section className="copilot-frame copilot-result copilot-summary" aria-labelledby={`${titleId}-summary`}>
                  <div className="copilot-summary-header">
                    <h3 id={`${titleId}-summary`} className="copilot-result-label font-semibold">Tóm tắt hội thoại AI</h3>
                    {!readOnly && <button type="button" className="copilot-link" disabled={!canGenerate || summary.loading || !!discardStep}
                      aria-label={summary.data && !summary.error ? 'Cập nhật tóm tắt' : undefined}
                      onClick={() => void summary.generate()}>
                      {summary.error ? 'Thử lại' : summary.data ? 'Cập nhật' : 'Tạo tóm tắt'}
                    </button>}
                  </div>
                  {summary.loading && <p role="status">Đang tạo tóm tắt…</p>}
                  {summary.error && <p role="alert">Chưa tạo được tóm tắt. Vui lòng thử lại.</p>}
                  {summary.data && <div className="copilot-summary-body" role="region" aria-label="Nội dung tóm tắt">
                    <p>{summary.data.summary}</p>
                    {summary.data.keyPoints?.length > 0 && <ul className="list-disc pl-4">
                      {summary.data.keyPoints.map((point, index) => <li key={index}>{point}</li>)}
                    </ul>}
                    {summary.data.nextAction && <div className="copilot-summary-next"><h4 className="font-semibold">Bước tiếp theo</h4><p>{summary.data.nextAction}</p></div>}
                  </div>}
                </section>
              )}
              <section className={`copilot-frame copilot-result ${failed && !isGenerating ? 'copilot-error' : ''}`}>
                <div className="flex items-center justify-between gap-2">
                  <h3 className="copilot-result-label flex items-center gap-1 font-semibold" aria-live="polite">
                    {failed && !isGenerating && <CircleAlert size={16} />}
                    {resultLabel}
                  </h3>
                  <button type="button" className="copilot-link shrink-0" onClick={onToggleHistory}>
                    Lịch sử{historyStatus === 'ready' ? ` (${history.length})` : ''}
                  </button>
                </div>
                {!isGenerating && !generateError && current && (
                  <p className="copilot-muted break-words text-[13px]">
                    <span>Người yêu cầu: {current.requesterName ?? 'Không rõ'}</span>
                    {' · '}<time dateTime={current.createdAt}>{formatTime(current.createdAt)}</time>
                  </p>
                )}
                {isGenerating ? (
                  <>
                    <p>Đang tìm trong kho chính sách…</p>
                    <div className="copilot-skeleton" aria-hidden="true"><i /><i /><i /></div>
                  </>
                ) : generateError ? (
                  <p role="alert">{generateError}</p>
                ) : showDraft && current ? (
                  <>
                    <p className="copilot-draft whitespace-pre-wrap break-words">{current.suggestedText}</p>
                    {current.citations.map(citation => (
                      <button
                        type="button"
                        className="copilot-source text-left"
                        key={citation.sourceId ?? `${citation.chunkId}-${citation.citationOrder}`}
                        onClick={() => onViewCitation(citation, current.id)}
                      >
                        <span className="copilot-link font-semibold">[{citation.citationOrder}]</span>
                        <span className="min-w-0 flex-1">
                          <span className="block break-words text-[13px] leading-5">{citation.documentTitle}</span>
                          {citation.pageNumber != null && (
                            <span className="copilot-muted block text-xs leading-[18px]">Trang {citation.pageNumber}</span>
                          )}
                        </span>
                        <Paperclip className="copilot-muted shrink-0" size={16} aria-hidden="true" />
                      </button>
                    ))}
                    {ready && <p className="copilot-muted text-[13px]">Vui lòng kiểm tra trước khi gửi.</p>}
                  </>
                ) : (
                  <p>{failed ? 'Trợ lý AI tạm thời không phản hồi. Phiếu vẫn xử lý và trả lời bình thường.'
                    : current?.status === 'INSUFFICIENT_EVIDENCE'
                      ? 'Kho chính sách chưa đủ căn cứ để đề xuất câu trả lời.'
                      : 'Trợ lý AI tìm trong kho chính sách đã công bố và soạn câu trả lời kèm nguồn. Bạn kiểm tra trước khi gửi cho khách.'}</p>
                )}
                {canRateFeedback && !isGenerating && !generateError && current &&
                  (current.status === 'GENERATED' || current.status === 'APPLIED') && (
                  <div className="copilot-feedback text-[13px]">
                    <div role="group" aria-label="Đánh giá gợi ý" aria-busy={saving} className="flex flex-wrap gap-2">
                      {(['HELPFUL', 'NOT_HELPFUL'] as const).map(rating => {
                        const Icon = rating === 'HELPFUL' ? ThumbsUp : ThumbsDown;
                        return (
                          <button key={rating} type="button" disabled={saving} aria-pressed={current.myFeedback === rating}
                            onClick={() => onRate(current.id, rating)}>
                            <Icon size={16} aria-hidden="true" />{feedbackLabels[rating]}
                          </button>
                        );
                      })}
                    </div>
                    {feedbackStatus === 'error' ? (
                      <p role="alert" className="mt-1 flex items-center gap-1">
                        <CircleAlert size={16} className="shrink-0" aria-hidden="true" />Chưa lưu được đánh giá. Vui lòng thử lại.
                      </p>
                    ) : (
                      <p role="status" className="copilot-muted">
                        {saving ? 'Đang lưu đánh giá…' : current.myFeedback ? 'Đã lưu đánh giá' : ''}
                      </p>
                    )}
                  </div>
                )}
              </section>

              {canGenerate && !discardStep && (
                <div className="copilot-actions flex flex-col gap-2">
                  {current?.status === 'DISCARDED' && (
                    <button type="button" className="copilot-button" onClick={onContinueManually}>
                      Tiếp tục soạn thủ công
                    </button>
                  )}
                  {ready && !isGenerating && onInsert && (
                    <button type="button" className="copilot-button copilot-tonal" disabled={discarding} onClick={onInsert}>
                      Chèn vào phản hồi
                    </button>
                  )}
                  <div className="flex flex-wrap gap-2">
                    <button
                      type="button" className="copilot-button" onClick={onGenerate}
                      disabled={isGenerating || discarding}
                    >
                      {isGenerating ? 'Đang tạo gợi ý…' : failed ? 'Thử lại' : current ? 'Tạo lại' : 'Tạo gợi ý trả lời'}
                    </button>
                    {ready && !isGenerating && (
                      <button type="button" className="copilot-button copilot-ghost" disabled={discarding} onClick={onDiscard}>Bỏ gợi ý</button>
                    )}
                  </div>
                </div>
              )}

              {discardStep && (
                <section className="copilot-frame flex flex-col gap-2.5" aria-labelledby={`${titleId}-discard`}>
                  <h3
                    ref={discardTitleRef}
                    tabIndex={-1}
                    id={`${titleId}-discard`}
                    className="font-semibold"
                    role={discardStep === 'error' ? 'alert' : undefined}
                  >
                    {discardStep === 'error' ? 'Chưa bỏ được gợi ý' : 'Bỏ gợi ý này?'}
                  </h3>
                  <p className="copilot-muted">
                    {discardStep === 'error' ? 'Gợi ý và bản nháp vẫn được giữ. Bạn có thể thử lại.'
                      : `Gợi ý của ${ticketNumber} sẽ được đánh dấu Đã bỏ. Nội dung đang soạn vẫn được giữ nguyên.`}
                  </p>
                  <button type="button" className="copilot-button" disabled={discarding} onClick={onCancelDiscard}>
                    {discardStep === 'error' ? 'Quay lại gợi ý' : 'Giữ gợi ý'}
                  </button>
                  <button type="button" className="copilot-button copilot-danger" disabled={discarding} onClick={onConfirmDiscard}>
                    {discarding ? 'Đang bỏ gợi ý…' : discardStep === 'error' ? 'Thử lại' : 'Bỏ gợi ý'}
                  </button>
                </section>
              )}
            </>
          )}
        </div>
      )}
    </dialog>
  );
}
