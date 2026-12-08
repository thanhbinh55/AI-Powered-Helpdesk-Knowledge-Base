import { useState } from 'react';
import { ArrowLeft } from 'lucide-react';
import { useHistoryState } from '../../lib/useHistoryState';
import { UserRole } from '../../types/api';
import { KnowledgeSearch } from './KnowledgeSearch';
import { KnowledgeLedger } from './KnowledgeLedger';
import { KnowledgeUpload } from './KnowledgeUpload';
import { KnowledgeDocumentDetail } from './KnowledgeDocumentDetail';
import { CHUNK_PAGE_SIZE } from './knowledgeView';
import './knowledge.css';

type Screen = 'SEARCH' | 'LEDGER' | 'UPLOAD' | 'DETAIL';

type View = { screen: Screen; origin: Screen; query: string; selection: { id: string; page: number; chunkId: string } };

/** Routes Knowledge screens using the authenticated role; each screen reads the server's current state. */
export function KnowledgeBaseView({ role }: { role: UserRole }) {
  const isAdmin = role === 'ADMIN';
  const home: Screen = isAdmin ? 'LEDGER' : 'SEARCH';
  const [view, setView] = useHistoryState<View>('knowledge', {
    screen: home, origin: home, query: '', selection: { id: '', page: 0, chunkId: '' },
  });
  const { screen, origin, query, selection } = view;
  const [notice, setNotice] = useState('');

  /** Opens the actual section page and rechecks source availability through the detail API. */
  const openDocument = (id: string, chunkIndex = 0, chunkId = '') => {
    // An uploaded file replaces its form in the history, so Back does not offer the form again.
    setView({ ...view, screen: 'DETAIL', origin: screen === 'UPLOAD' ? 'LEDGER' : screen,
      selection: { id, page: Math.floor(chunkIndex / CHUNK_PAGE_SIZE), chunkId } }, screen === 'UPLOAD');
  };
  const navigate = (target: Screen) => { setNotice(''); if (target !== screen) setView({ ...view, screen: target }); };

  return <section className="kb-view" aria-label="Kho chính sách">
    {isAdmin && <nav className="kb-nav" aria-label="Điều hướng kho chính sách">
      <button aria-current={screen === 'SEARCH' ? 'page' : undefined} onClick={() => navigate('SEARCH')}>Tìm kiếm chính sách</button>
      <button aria-current={screen === 'LEDGER' ? 'page' : undefined} onClick={() => navigate('LEDGER')}>Quản lý tài liệu</button>
    </nav>}
    {(screen === 'UPLOAD' || screen === 'DETAIL') && <button className="kb-link kb-back" onClick={() => navigate(screen === 'UPLOAD' ? 'LEDGER' : origin)}>
      <ArrowLeft size={16} /> {origin === 'SEARCH' && screen === 'DETAIL' ? 'Quay lại tìm kiếm' : 'Quản lý tài liệu'}
    </button>}
    {notice && <p className="kb-success" role="status">{notice}</p>}
    {screen === 'SEARCH' && <KnowledgeSearch key={query} query={query} onSearch={next => setView({ ...view, query: next })} onOpen={openDocument} />}
    {screen === 'LEDGER' && isAdmin && <KnowledgeLedger onOpen={openDocument} onUpload={() => navigate('UPLOAD')} />}
    {screen === 'UPLOAD' && isAdmin && <KnowledgeUpload onCancel={() => navigate('LEDGER')} onUploaded={document => {
      setNotice('Đã tải lên tài liệu.');
      openDocument(document.id);
    }} />}
    {screen === 'DETAIL' && <KnowledgeDocumentDetail key={selection.id + selection.chunkId} id={selection.id} initialPage={selection.page}
      highlightedChunkId={selection.chunkId} isAdmin={isAdmin} />}
  </section>;
}
