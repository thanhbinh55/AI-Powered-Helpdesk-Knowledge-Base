import { useEffect, useId, useRef, useState } from 'react';
import { plainText } from '../../../lib/plainText';
import { X } from 'lucide-react';
import type { AISuggestionCitationDto } from '../../../types/api';
import { aiWorkflowApi } from '../../../services/aiWorkflowApi';
import './copilot.css';

interface CitationModalProps {
  ticketId: string;
  citation: { source: AISuggestionCitationDto; suggestionId: string } | null;
  onClose: () => void;
}

function CitationOrigin({ ticketId, suggestionId, chunkId }: {
  ticketId: string; suggestionId: string; chunkId: string;
}) {
  const [origin, setOrigin] = useState<string | null | false>();
  useEffect(() => {
    const controller = new AbortController();
    void aiWorkflowApi.getCitationOrigin(ticketId, suggestionId, chunkId, controller.signal).then(url => {
      if (!controller.signal.aborted) setOrigin(url && /^https?:\/\//i.test(url) ? url : null);
    }).catch(() => {
      if (!controller.signal.aborted) setOrigin(false);
    });
    return () => controller.abort();
  }, [ticketId, suggestionId, chunkId]);
  if (origin === undefined) return <p role="status" className="copilot-muted text-sm">Đang tải link nguồn…</p>;
  if (!origin) return <p className="copilot-muted text-sm">
    {origin === false ? 'Không tải được link nguồn.' : 'Tài liệu chưa khai báo link nguồn gốc.'}
  </p>;
  return <a className="copilot-link inline-block underline" href={origin} target="_blank" rel="noopener noreferrer">
    Mở nguồn gốc
  </a>;
}

/** Shows the excerpt snapshot saved with the suggestion, not the current document (it may be archived). */
export function CitationModal({ ticketId, citation, onClose }: CitationModalProps) {
  const ref = useRef<HTMLDialogElement>(null);
  const titleId = useId();
  const isOpen = citation !== null;
  const source = citation?.source;

  useEffect(() => {
    const dialog = ref.current;
    if (!dialog || !isOpen) return;
    dialog.showModal();
    return () => dialog.close();
  }, [isOpen]);

  return (
    <dialog
      ref={ref}
      className="copilot-surface m-auto max-h-[85dvh] w-[calc(100%-32px)] max-w-lg overflow-y-auto rounded-lg border border-[var(--copilot-line)] p-5"
      aria-labelledby={titleId}
      onCancel={event => {
        event.preventDefault();
        onClose();
      }}
    >
      {citation && source && (
        <div className="space-y-3">
          <header className="flex items-center justify-between gap-3">
            <h2 id={titleId} className="text-base font-semibold leading-6">Nguồn [{source.citationOrder}]</h2>
            <button className="copilot-icon" type="button" aria-label="Đóng nguồn trích dẫn" onClick={onClose}>
              <X size={18} />
            </button>
          </header>
          <h3 className="break-words font-semibold">{source.documentTitle}</h3>
          {source.pageNumber != null && <p className="copilot-muted text-sm">Trang {source.pageNumber}</p>}
          <CitationOrigin key={`${ticketId}:${citation.suggestionId}:${source.chunkId}`} ticketId={ticketId}
            suggestionId={citation.suggestionId} chunkId={source.chunkId} />
          <blockquote className="copilot-frame copilot-result whitespace-pre-wrap [overflow-wrap:anywhere]">
            {plainText(source.excerpt)}
          </blockquote>
        </div>
      )}
    </dialog>
  );
}
