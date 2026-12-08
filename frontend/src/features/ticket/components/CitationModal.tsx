import { useEffect, useId, useRef } from 'react';
import { plainText } from '../../../lib/plainText';
import { X } from 'lucide-react';
import type { AISuggestionCitationDto } from '../../../types/api';
import './copilot.css';

interface CitationModalProps {
  citation: AISuggestionCitationDto | null;
  onClose: () => void;
}

/** Shows the excerpt snapshot saved with the suggestion, not the current document (it may be archived). */
export function CitationModal({ citation, onClose }: CitationModalProps) {
  const ref = useRef<HTMLDialogElement>(null);
  const titleId = useId();
  const isOpen = citation !== null;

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
      {citation && (
        <div className="space-y-3">
          <header className="flex items-center justify-between gap-3">
            <h2 id={titleId} className="text-base font-semibold leading-6">Nguồn [{citation.citationOrder}]</h2>
            <button className="copilot-icon" type="button" aria-label="Đóng nguồn trích dẫn" onClick={onClose}>
              <X size={18} />
            </button>
          </header>
          <h3 className="break-words font-semibold">{citation.documentTitle}</h3>
          {citation.pageNumber != null && <p className="copilot-muted text-sm">Trang {citation.pageNumber}</p>}
          <blockquote className="copilot-frame copilot-result whitespace-pre-wrap [overflow-wrap:anywhere]">
            {plainText(citation.excerpt)}
          </blockquote>
        </div>
      )}
    </dialog>
  );
}
