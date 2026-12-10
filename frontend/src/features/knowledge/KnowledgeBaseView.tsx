import { useLayoutEffect, useRef, useState } from 'react';
import { ArrowLeft } from 'lucide-react';
import { useHistoryState } from '../../lib/useHistoryState';
import { ArticleDraft, UserRole } from '../../types/api';
import { KnowledgeSearch } from './KnowledgeSearch';
import { KnowledgeLedger } from './KnowledgeLedger';
import { KnowledgeUpload } from './KnowledgeUpload';
import { KnowledgeArticleEditor, newArticleDraftKey, UnsavedArticle, writeArticleDraft } from './KnowledgeArticleEditor';
import { DocumentDetailView, KnowledgeDocumentDetail } from './KnowledgeDocumentDetail';
import { CHUNK_PAGE_SIZE } from './knowledgeView';
import './knowledge.css';

type Screen = 'SEARCH' | 'LEDGER' | 'UPLOAD' | 'EDITOR' | 'DETAIL';

type View = { screen: Screen; origin: Screen; query: string; editorId?: string; draft?: ArticleDraft; editorDraftKey?: string; unsaved?: UnsavedArticle;
  selection: { id: string; page: number; chunkId: string; detailView?: DocumentDetailView } };

/** Routes Knowledge screens using the authenticated role; each screen reads the server's current state. */
export function KnowledgeBaseView({ role, draft }: { role: UserRole; draft?: ArticleDraft }) {
  const isAdmin = role === 'ADMIN';
  const home: Screen = isAdmin ? 'LEDGER' : 'SEARCH';
  const [view, setView] = useHistoryState<View>('knowledge', {
    screen: draft && isAdmin ? 'EDITOR' : home, origin: home, query: '', draft, selection: { id: '', page: 0, chunkId: '' },
  });
  const { screen, origin, query, selection } = view;
  const focusSearch = useRef(false);
  useLayoutEffect(() => {
    if (screen === 'SEARCH') focusSearch.current = false;
  }, [screen]);
  useLayoutEffect(() => {
    if (!isAdmin || screen !== 'EDITOR' || view.editorDraftKey) return;
    // A draft can be flushed even after Back changes the current history entry.
    const editorDraftKey = newArticleDraftKey();
    if (view.unsaved) writeArticleDraft(editorDraftKey, view.unsaved);
    setView({ ...view, editorDraftKey, unsaved: undefined }, true);
  }, [isAdmin, screen, view, setView]);
  const [notice, setNotice] = useState('');
  const searchActive = screen === 'SEARCH' || (screen === 'DETAIL' && origin === 'SEARCH');

  /** Opens the actual section page and rechecks source availability through the detail API. */
  const openDocument = (id: string, chunkIndex = 0, chunkId = '') => {
    const fromForm = screen === 'UPLOAD' || screen === 'EDITOR';
    setView({ ...view, screen: 'DETAIL', editorId: undefined, draft: undefined, editorDraftKey: undefined, unsaved: undefined,
      origin: screen === 'EDITOR' && view.editorId ? origin : fromForm ? 'LEDGER' : screen,
      selection: { id, page: Math.floor(chunkIndex / CHUNK_PAGE_SIZE), chunkId } }, fromForm);
  };
  const navigate = (target: Screen) => { setNotice(''); if (target !== screen) setView({ ...view, screen: target }); };

  return <main className="kb-view" aria-label="Kho chính sách">
    {isAdmin && screen !== 'EDITOR' && <nav className="kb-nav" aria-label="Điều hướng kho chính sách">
      <button aria-current={searchActive ? 'page' : undefined} onClick={() => navigate('SEARCH')}>Tìm kiếm chính sách</button>
      <button aria-current={searchActive ? undefined : 'page'} onClick={() => navigate('LEDGER')}>Quản lý tài liệu</button>
    </nav>}
    {(screen === 'UPLOAD' || screen === 'DETAIL') && <button className="kb-link kb-back" onClick={() => navigate(screen === 'UPLOAD' ? 'LEDGER' : origin)}>
      <ArrowLeft size={16} /> {origin === 'SEARCH' && screen === 'DETAIL' ? 'Quay lại tìm kiếm' : 'Quản lý tài liệu'}
    </button>}
    {notice && <p className="kb-success" role="status">{notice}</p>}
    {screen === 'SEARCH' && <KnowledgeSearch query={query} autoFocus={focusSearch.current}
      onSearch={next => setView({ ...view, query: next })} onOpen={openDocument} />}
    {screen === 'LEDGER' && isAdmin && <KnowledgeLedger onOpen={openDocument} onUpload={() => navigate('UPLOAD')}
      onCompose={() => { setNotice(''); setView({ ...view, screen: 'EDITOR', editorId: undefined, draft: undefined }); }} />}
    {screen === 'UPLOAD' && isAdmin && <KnowledgeUpload onCancel={() => navigate('LEDGER')} onUploaded={document => {
      setNotice('Đã tải lên tài liệu.');
      openDocument(document.id);
    }} />}
    {screen === 'EDITOR' && isAdmin && view.editorDraftKey && <KnowledgeArticleEditor key={view.editorDraftKey}
      id={view.editorId} draft={view.draft} draftKey={view.editorDraftKey}
      onCancel={() => window.history.back()} onSaved={document => {
        setNotice(view.editorId ? 'Đã lưu thay đổi.' : 'Đã lưu bài viết.');
        openDocument(document.id);
      }} />}
    {screen === 'DETAIL' && <KnowledgeDocumentDetail key={selection.id + selection.chunkId} id={selection.id} initialPage={selection.page}
      highlightedChunkId={selection.chunkId} isAdmin={isAdmin}
      detailView={selection.detailView} onViewChange={detailView => setView({ ...view, selection: { ...selection, detailView } }, true)}
      onSearchAgain={origin === 'SEARCH' && selection.chunkId ? () => {
        focusSearch.current = true;
        setView({ ...view, screen: 'SEARCH' }, true);
      } : undefined}
      onEdit={() => { setNotice(''); setView({ ...view, screen: 'EDITOR', editorId: selection.id }); }} />}
  </main>;
}
