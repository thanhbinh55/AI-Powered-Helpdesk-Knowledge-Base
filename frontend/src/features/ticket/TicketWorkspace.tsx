import { useEffect, useRef, useState } from 'react';
import { TicketDetail } from './TicketDetail';
import type { ArticleDraft } from '../../types/api';
import type { StaffTicketSelection } from './ticketView';

interface TicketWorkspaceProps {
  selection: StaffTicketSelection;
  onCollapseQueue: () => void;
  onSendMessage: (ticketId: string, content: string, isInternal: boolean, suggestionId?: string) => Promise<void>;
  onChange: (claimed?: boolean) => void;
  onBack: () => void;
  onAccessLost: () => void;
  onComposeArticle: (draft: ArticleDraft) => void;
}

export function TicketWorkspace({ selection, onCollapseQueue, onSendMessage, onChange, onBack, onAccessLost, onComposeArticle }: TicketWorkspaceProps) {
  const workspace = useRef<HTMLElement>(null);
  const [copilotSlot, setCopilotSlot] = useState<HTMLDivElement | null>(null);

  useEffect(() => {
    const section = workspace.current;
    if (!section || !copilotSlot) return;

    // Recheck on panel or viewport resize so the queue can be reopened manually.
    const updateLayout = () => {
      if (!copilotSlot.offsetWidth) return;
      if (section.getBoundingClientRect().width < 480) onCollapseQueue();
      section.querySelector('.tk-composer form')?.scrollIntoView({ block: 'nearest' });
    };
    const observer = new ResizeObserver(updateLayout);
    observer.observe(copilotSlot);
    window.addEventListener('resize', updateLayout);
    return () => {
      observer.disconnect();
      window.removeEventListener('resize', updateLayout);
    };
  }, [copilotSlot, onCollapseQueue]);

  return <>
    <section ref={workspace} className="tk tk-workspace" aria-label="Chi tiết yêu cầu">
      <TicketDetail {...selection} copilotSlot={copilotSlot}
        onChange={claimed => onChange(claimed && workspace.current !== null)} onBack={onBack} onAccessLost={onAccessLost} onComposeArticle={onComposeArticle}
        onSend={(body, visibility, suggestionId) => onSendMessage(selection.id, body, visibility === 'INTERNAL', suggestionId)} />
    </section>
    <div ref={setCopilotSlot} className="h-[calc(100dvh-var(--shell-top))] shrink-0" />
  </>;
}
