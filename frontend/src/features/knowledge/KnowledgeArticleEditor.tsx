import { FormEvent, useCallback, useEffect, useRef, useState } from 'react';
import { ArrowLeft } from 'lucide-react';
import { knowledgeApi } from '../../services/knowledgeApi';
import { ArticleDraft, KNOWLEDGE_CATEGORIES, KnowledgeDocumentDto, KnowledgeDocumentDetailDto } from '../../types/api';
import { CHUNK_PAGE_SIZE, isProcessing, KnowledgeMarkdown, LoadError, MAX_TITLE_LENGTH, useKnowledgeAction, useKnowledgeResource } from './knowledgeView';

type EditorProps = { onCancel: () => void; onSaved: (document: KnowledgeDocumentDto) => void };

export function KnowledgeArticleEditor({ id, draft, onCancel, onSaved }: EditorProps & { id?: string; draft?: ArticleDraft }) {
  const load = useCallback((signal: AbortSignal) => id
    ? knowledgeApi.getDocument(id, 0, CHUNK_PAGE_SIZE, signal) : Promise.resolve(null), [id]);
  const { data, loading, error, reload } = useKnowledgeResource(load);
  if (id && (loading || error || !data || data.content == null || data.status === 'ARCHIVED' || isProcessing(data))) {
    return <>
      <button className="kb-link kb-back" onClick={onCancel}><ArrowLeft size={16} /> Quay lại</button>
      {loading ? <p role="status">Đang tải bài viết…</p> : error ? <LoadError error={error} onRetry={reload} />
        : <p className="kb-alert" role="alert">Bài viết hiện không thể chỉnh sửa.</p>}
    </>;
  }
  return <ArticleForm article={id ? data : null} draft={id ? undefined : draft} onCancel={onCancel} onSaved={onSaved} />;
}

function ArticleForm({ article, draft, onCancel, onSaved }: EditorProps & { article?: KnowledgeDocumentDetailDto | null; draft?: ArticleDraft }) {
  const initialTitle = article?.title ?? '';
  const initialCategory = article?.category ?? '';
  const initialTags = article?.tags?.join(', ') ?? '';
  const initialContent = article?.content ?? '';
  const [title, setTitle] = useState(draft?.title.slice(0, MAX_TITLE_LENGTH) ?? initialTitle);
  const [category, setCategory] = useState(initialCategory);
  const [tags, setTags] = useState(initialTags);
  const [content, setContent] = useState(draft?.content ?? initialContent);
  const [preview, setPreview] = useState(false);
  const discard = useRef<HTMLDialogElement>(null);
  const action = useKnowledgeAction();
  const valid = title.trim() && category.trim() && content.trim();
  const dirty = title !== initialTitle || category !== initialCategory || tags !== initialTags || content !== initialContent;
  useEffect(() => {
    if (!dirty) return;
    const warn = (event: BeforeUnloadEvent) => {
      event.preventDefault();
      event.returnValue = true;
    };
    window.addEventListener('beforeunload', warn);
    return () => window.removeEventListener('beforeunload', warn);
  }, [dirty]);
  const cancel = () => {
    if (dirty) discard.current?.showModal();
    else onCancel();
  };
  const submit = (event: FormEvent) => {
    event.preventDefault();
    if (!valid) return;
    const seen = new Set<string>();
    const uniqueTags = tags.split(',').map(tag => tag.trim()).filter(tag => {
      const key = tag.toLocaleLowerCase('vi');
      if (!key || seen.has(key)) return false;
      seen.add(key);
      return true;
    });
    const payload = { title: title.trim(), category, tags: uniqueTags, content };
    void action.run(signal => article ? knowledgeApi.updateArticle(article.id, payload, signal)
      : knowledgeApi.createArticle(payload, signal), onSaved);
  };

  return <>
    <button className="kb-link kb-back" disabled={action.busy} onClick={cancel}><ArrowLeft size={16} /> Quay lại</button>
    <header className="kb-heading"><h1>{article ? 'Sửa bài viết' : 'Soạn bài mới'}</h1>
      {draft && <p>Bản nháp lấy từ phiếu. Bỏ tên, số điện thoại, địa chỉ và mã phiếu của khách trước khi lưu.</p>}</header>
    <form className="kb-editor" onSubmit={submit}>
      <fieldset className="kb-editor-fields" disabled={action.busy}>
        <div className="kb-editor-title"><label htmlFor="kb-editor-title">Tiêu đề</label>
          <input id="kb-editor-title" value={title} maxLength={MAX_TITLE_LENGTH} required onChange={event => setTitle(event.target.value)} /></div>
        <div><label htmlFor="kb-editor-category">Danh mục</label><select id="kb-editor-category" value={category} required onChange={event => setCategory(event.target.value)}>
          <option value="">Chọn danh mục</option>
          {initialCategory && !KNOWLEDGE_CATEGORIES.some(item => item === initialCategory) && <option>{initialCategory}</option>}
          {KNOWLEDGE_CATEGORIES.map(item => <option key={item}>{item}</option>)}
        </select></div>
        <div><label htmlFor="kb-editor-tags">Thẻ</label>
          <input id="kb-editor-tags" value={tags} onChange={event => setTags(event.target.value)} placeholder="Cách nhau bằng dấu phẩy" /></div>
      </fieldset>
      <div className="kb-nav kb-editor-switch" role="group" aria-label="Chế độ soạn bài">
        <button type="button" aria-pressed={!preview} onClick={() => setPreview(false)}>Soạn</button>
        <button type="button" aria-pressed={preview} onClick={() => setPreview(true)}>Xem trước</button>
      </div>
      <div className="kb-editor-panes" data-preview={preview}>
        <div className="kb-editor-source"><label htmlFor="kb-editor-source">Nội dung Markdown</label>
          <textarea id="kb-editor-source" rows={20} value={content} required disabled={action.busy} onChange={event => setContent(event.target.value)} /></div>
        <section className="kb-editor-preview" aria-labelledby="kb-preview-title"><h2 id="kb-preview-title">Xem trước</h2>
          <div className="kb-markdown">{content.trim() ? <KnowledgeMarkdown>{content}</KnowledgeMarkdown>
            : <p className="kb-caption">Bản xem trước sẽ hiện khi bạn nhập nội dung.</p>}</div>
        </section>
      </div>
      {action.error && <p className="kb-alert" role="alert">{action.error}</p>}
      <footer className="kb-actions">
        {action.busy && <span className="kb-caption" role="status">Đang lưu bài viết…</span>}
        <button type="button" disabled={action.busy} onClick={cancel}>Hủy</button>
        <button type="submit" className="kb-primary" disabled={!valid || action.busy}>Lưu bài viết</button>
      </footer>
    </form>
    <dialog className="kb-dialog kb-discard" ref={discard} aria-labelledby="kb-discard-title">
      <h2 id="kb-discard-title">Bỏ thay đổi?</h2>
      <p>Thay đổi chưa lưu sẽ mất nếu bạn rời trang.</p>
      <footer><button onClick={() => discard.current?.close()}>Tiếp tục soạn</button>
        <button className="kb-primary" onClick={onCancel}>Bỏ thay đổi</button></footer>
    </dialog>
  </>;
}
