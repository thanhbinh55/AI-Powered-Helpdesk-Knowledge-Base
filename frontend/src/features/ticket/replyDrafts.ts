import { useSyncExternalStore } from 'react';

type ReplyDraft = { PUBLIC: string; INTERNAL: string; suggestionId?: string; staleSuggestionId?: string; sending?: boolean };
const emptyDraft: ReplyDraft = { PUBLIC: '', INTERNAL: '' };
const listeners = new Set<() => void>();
let accountId: string | undefined;
let drafts = new Map<string, ReplyDraft>();

function subscribe(listener: () => void) {
  listeners.add(listener);
  return () => { listeners.delete(listener); };
}

function warnBeforeUnload(event: BeforeUnloadEvent) {
  event.preventDefault();
  event.returnValue = true;
}

function notify() {
  if ([...drafts.values()].some(draft => draft.PUBLIC.trim() || draft.INTERNAL.trim())) {
    window.addEventListener('beforeunload', warnBeforeUnload);
  } else {
    window.removeEventListener('beforeunload', warnBeforeUnload);
  }
  listeners.forEach(listener => listener());
}

export function setReplyDraftAccount(id?: string) {
  if (accountId === id) return;
  accountId = id;
  drafts = new Map();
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
