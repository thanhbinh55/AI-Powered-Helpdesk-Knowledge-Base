import { useSyncExternalStore } from 'react';
import type { MessageVisibility } from '../../types/api';

type ReplyDraft = { PUBLIC: string; INTERNAL: string; suggestionId?: string; staleSuggestionId?: string; sending?: MessageVisibility };
const emptyDraft: ReplyDraft = { PUBLIC: '', INTERNAL: '' };
const listeners = new Set<() => void>();
let accountId: string | undefined;
let drafts = new Map<string, ReplyDraft>();
const editable = new Map<string, { publicReply: boolean; internalNote: boolean }>();

function subscribe(listener: () => void) {
  listeners.add(listener);
  return () => { listeners.delete(listener); };
}

function warnBeforeUnload(event: BeforeUnloadEvent) {
  event.preventDefault();
  event.returnValue = true;
}

function updateWarning() {
  const hasEditableDraft = [...drafts].some(([id, draft]) => {
    const access = editable.get(id);
    return (access?.publicReply && draft.PUBLIC.trim()) || (access?.internalNote && draft.INTERNAL.trim());
  });
  if (hasEditableDraft) {
    window.addEventListener('beforeunload', warnBeforeUnload);
  } else {
    window.removeEventListener('beforeunload', warnBeforeUnload);
  }
}

function notify() {
  updateWarning();
  listeners.forEach(listener => listener());
}

export function setReplyDraftAccess(actorId: string, ticketId: string, publicReply: boolean, internalNote: boolean) {
  if (actorId !== accountId) return;
  if (publicReply || internalNote) editable.set(ticketId, { publicReply, internalNote });
  else editable.delete(ticketId);
  updateWarning();
}

export function clearReplyDraftAccess() {
  editable.clear();
  updateWarning();
}

export function setReplyDraftAccount(id?: string) {
  if (accountId === id) return;
  accountId = id;
  drafts = new Map();
  editable.clear();
  notify();
}

export function useReplyDraft(actorId: string, ticketId: string) {
  const accountDrafts = drafts;
  const getDraft = () => actorId === accountId ? drafts.get(ticketId) ?? emptyDraft : emptyDraft;
  const draft = useSyncExternalStore(subscribe, getDraft);

  function setDraft(update: (previous: ReplyDraft) => ReplyDraft) {
    if (accountDrafts !== drafts || actorId !== accountId) return;
    const next = update(getDraft());
    if (!next.PUBLIC && !next.INTERNAL && !next.sending) drafts.delete(ticketId);
    else drafts.set(ticketId, next);
    notify();
  }
  return { draft, setDraft };
}
