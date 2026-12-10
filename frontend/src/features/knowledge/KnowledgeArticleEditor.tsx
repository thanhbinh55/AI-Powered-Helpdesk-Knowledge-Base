import { FormEvent, useCallback, useEffect, useLayoutEffect, useRef, useState } from 'react';
import { ArrowLeft } from 'lucide-react';
import { ApiClientError } from '../../lib/apiClient';
import { vietnameseValidation } from '../../lib/vietnameseValidation';
import { knowledgeApi } from '../../services/knowledgeApi';
import { ArticleDraft, KNOWLEDGE_CATEGORIES, KnowledgeDocumentDto, KnowledgeDocumentDetailDto } from '../../types/api';
import { CHUNK_PAGE_SIZE, KnowledgeMarkdown, LoadError, MAX_TITLE_LENGTH, useKnowledgeAction, useKnowledgeResource } from './knowledgeView';

type ArticleFields = { title: string; category: string; tags: string; content: string };
export type UnsavedArticle = ArticleFields & { version?: number; base?: ArticleFields };

const fieldLabels = { title: 'Tiêu đề', category: 'Danh mục', tags: 'Thẻ', content: 'Nội dung Markdown' };
const articleFields = (article: KnowledgeDocumentDetailDto): ArticleFields => ({
  title: article.title, category: article.category ?? '', tags: article.tags?.join(', ') ?? '', content: article.content ?? '',
});

function parseTags(tags: string) {
  const seen = new Set<string>();
  return tags.split(',').map(tag => tag.trim()).filter(tag => {
    const key = tag.toLocaleLowerCase('vi');
    if (!key || seen.has(key)) return false;
    seen.add(key);
    return true;
  });
}

function sameField(key: keyof ArticleFields, left: string, right: string) {
  if (key === 'tags') return JSON.stringify(parseTags(left)) === JSON.stringify(parseTags(right));
  return key === 'content' ? left === right : left.trim() === right.trim();
}

// Same cap as the server's KnowledgeArticleRequest.content.
export const MAX_ARTICLE_LENGTH = 360_000;

const DRAFT_PREFIX = 'kb-article-draft:';

// Storage can be blocked, full or hold a corrupt value; a lost draft must never break the editor.
function readDraft(key: string): UnsavedArticle | null {
  try { return JSON.parse(sessionStorage.getItem(key) ?? 'null'); } catch { return null; }
}

export function writeArticleDraft(key: string, draft: UnsavedArticle) {
  try { sessionStorage.setItem(key, JSON.stringify(draft)); } catch { /* keep editing without a saved draft */ }
}

function removeDraft(key: string) {
  try { sessionStorage.removeItem(key); } catch { /* nothing to remove */ }
}

/** Called when the session ends so a shared browser keeps no article text. */
export function clearArticleDrafts() {
  try {
    Object.keys(sessionStorage).filter(key => key.startsWith(DRAFT_PREFIX)).forEach(key => sessionStorage.removeItem(key));
  } catch { /* storage unavailable */ }
}

export const newArticleDraftKey = () => `${DRAFT_PREFIX}${crypto.getRandomValues(new Uint32Array(4)).join('-')}`;

type EditorProps = {
  draft?: ArticleDraft;
  draftKey: string;
  onCancel: () => void;
  onSaved: (document: KnowledgeDocumentDto) => void;
};

export function KnowledgeArticleEditor({ id, ...props }: EditorProps & { id?: string }) {
  const { onCancel } = props;
  const load = useCallback((signal: AbortSignal) => id
    ? knowledgeApi.getDocument(id, 0, CHUNK_PAGE_SIZE, signal) : Promise.resolve(null), [id]);
  const { data, loading, error, reload } = useKnowledgeResource(load);
  if (id && (loading || error || !data || data.content == null || data.status === 'ARCHIVED')) {
    return <>
      <button className="kb-link kb-back" onClick={onCancel}><ArrowLeft size={16} /> Quay lại</button>
      {loading ? <p role="status">Đang tải bài viết…</p> : error ? <LoadError error={error} onRetry={reload} />
        : <p className="kb-alert" role="alert">Bài viết hiện không thể chỉnh sửa.</p>}
    </>;
  }
  return <ArticleForm article={id ? data : null} {...props} />;
}

function ArticleForm({ article, draft, draftKey, onCancel, onSaved }: EditorProps & { article?: KnowledgeDocumentDetailDto | null }) {
  const initial = article ? articleFields(article) : {
    title: draft?.title.slice(0, MAX_TITLE_LENGTH) ?? '', category: '', tags: '', content: draft?.content ?? '',
  };
  const [unsaved] = useState<UnsavedArticle | null>(() => readDraft(draftKey));
  const [fields, setFields] = useState<ArticleFields>(() => ({
    title: unsaved?.title ?? initial.title,
    category: unsaved?.category ?? initial.category,
    tags: unsaved?.tags ?? initial.tags,
    content: unsaved?.content ?? initial.content,
  }));
  const { title, category, tags, content } = fields;
  const setField = (key: keyof ArticleFields, value: string) => setFields(previous => ({ ...previous, [key]: value }));
  const [preview, setPreview] = useState(false);
  const discard = useRef<HTMLDialogElement>(null);
  const action = useKnowledgeAction();
  const uniqueTags = parseTags(tags);
  const invalidTags = uniqueTags.length > 20 || uniqueTags.some(tag => tag.length > 50);
  const tooLong = content.length > MAX_ARTICLE_LENGTH;
  const valid = title.trim() && category.trim() && content.trim() && !invalidTags && !tooLong;
  const [baseVersion, setBaseVersion] = useState(unsaved?.version ?? article?.currentVersion);
  const [base, setBase] = useState(() => unsaved?.base ?? (baseVersion === article?.currentVersion ? initial : undefined));
  const [needsReview, setNeedsReview] = useState(baseVersion !== article?.currentVersion);
  const [latest, setLatest] = useState<KnowledgeDocumentDetailDto | null>(null);
  const keys = Object.keys(fieldLabels) as (keyof ArticleFields)[];
  const dirty = !base || keys.some(key => fields[key] !== base[key]);
  const latestFields = latest && articleFields(latest);
  const merged = { ...fields };
  const overwrites: string[] = [];
  if (latestFields) {
    for (const key of keys) {
      if (base && sameField(key, fields[key], base[key])) {
        merged[key] = latestFields[key];
      } else if ((!base || !sameField(key, latestFields[key], base[key])) &&
                 !sameField(key, fields[key], latestFields[key])) {
        overwrites.push(fieldLabels[key]);
      }
    }
  }
  useEffect(() => {
    if (!dirty) return;
    const warn = (event: BeforeUnloadEvent) => {
      event.preventDefault();
      event.returnValue = true;
    };
    window.addEventListener('beforeunload', warn);
    return () => window.removeEventListener('beforeunload', warn);
  }, [dirty]);
  const pending = useRef<UnsavedArticle>();
  const flushDraft = useCallback(() => {
    if (!pending.current) return;
    writeArticleDraft(draftKey, pending.current);
    pending.current = undefined;
  }, [draftKey]);
  const clearDraft = useCallback(() => {
    pending.current = undefined;
    removeDraft(draftKey);
  }, [draftKey]);
  useLayoutEffect(() => {
    window.addEventListener('pagehide', flushDraft);
    return () => {
      window.removeEventListener('pagehide', flushDraft);
      flushDraft();
    };
  }, [flushDraft]);
  useLayoutEffect(() => {
    if (!dirty) return clearDraft();
    pending.current = { ...fields, version: baseVersion, base: article ? base : undefined };
    const timer = setTimeout(flushDraft, 300);
    return () => clearTimeout(timer);
  }, [clearDraft, flushDraft, dirty, fields, article, baseVersion, base]);
  const cancel = () => {
    if (dirty) discard.current?.showModal();
    else onCancel();
  };
  const reviewLatest = () => {
    if (!article) return;
    void action.run(async signal => {
      const current = await knowledgeApi.getDocument(article.id, 0, CHUNK_PAGE_SIZE, signal);
      if (current.status === 'ARCHIVED' || current.content == null || current.currentVersion == null) {
        throw new Error('Bài viết hiện không thể chỉnh sửa.');
      }
      return current;
    }, setLatest);
  };
  const submit = (event: FormEvent) => {
    event.preventDefault();
    if (!valid || needsReview) return;
    const payload = { title: title.trim(), category, tags: uniqueTags, content, expectedVersion: article ? baseVersion : undefined };
    void action.run(async signal => {
      if (!article) return knowledgeApi.createArticle(payload, signal);
      try {
        return await knowledgeApi.updateArticle(article.id, payload, signal);
      } catch (error) {
        if (error instanceof ApiClientError && error.code === 'CONFLICT' && !signal.aborted) {
          setNeedsReview(true);
          throw new Error('Bài viết đã có phiên bản mới. Hãy xem phiên bản mới nhất trước khi lưu lại.');
        }
        throw error;
      }
    }, document => {
      clearDraft();
      onSaved(document);
    });
  };

  return <>
    <button className="kb-link kb-back" disabled={action.busy} onClick={cancel}><ArrowLeft size={16} /> Quay lại</button>
    <header className="kb-heading"><h1>{article ? 'Sửa bài viết' : 'Soạn bài mới'}</h1>
      {draft && <p>Bản nháp lấy từ phiếu. Bỏ tên, số điện thoại, địa chỉ và mã phiếu của khách trước khi lưu.</p>}</header>
    <form {...vietnameseValidation} className="kb-editor" onSubmit={submit}>
      <fieldset className="kb-editor-fields" disabled={action.busy}>
        <div className="kb-editor-title"><label htmlFor="kb-editor-title">Tiêu đề</label>
          <input id="kb-editor-title" value={title} maxLength={MAX_TITLE_LENGTH} required onChange={event => setField('title', event.target.value)} /></div>
        <div><label htmlFor="kb-editor-category">Danh mục</label><select id="kb-editor-category" value={category} required onChange={event => setField('category', event.target.value)}>
          <option value="">Chọn danh mục</option>
          {category && !KNOWLEDGE_CATEGORIES.some(item => item === category) && <option>{category}</option>}
          {KNOWLEDGE_CATEGORIES.map(item => <option key={item}>{item}</option>)}
        </select></div>
        <div><label htmlFor="kb-editor-tags">Thẻ</label>
          <input id="kb-editor-tags" value={tags} onChange={event => setField('tags', event.target.value)} placeholder="Ví dụ: HDMI, TV"
            aria-invalid={invalidTags || undefined} aria-describedby={invalidTags ? 'kb-editor-tags-error' : undefined} />
          {invalidTags && <p id="kb-editor-tags-error" className="kb-alert" role="alert">Tối đa 20 thẻ, mỗi thẻ tối đa 50 ký tự.</p>}
        </div>
      </fieldset>
      <div className="kb-nav kb-editor-switch" role="group" aria-label="Chế độ soạn bài">
        <button type="button" aria-pressed={!preview} onClick={() => setPreview(false)}>Soạn</button>
        <button type="button" aria-pressed={preview} onClick={() => setPreview(true)}>Xem trước</button>
      </div>
      <div className="kb-editor-panes" data-preview={preview}>
        <div className="kb-editor-source"><label htmlFor="kb-editor-source">Nội dung Markdown</label>
          <textarea id="kb-editor-source" rows={20} value={content} required disabled={action.busy} onChange={event => setField('content', event.target.value)}
            aria-invalid={tooLong || undefined} aria-describedby={tooLong ? 'kb-editor-source-error' : undefined} />
          {tooLong && <p id="kb-editor-source-error" className="kb-alert" role="alert">
            Nội dung tối đa {MAX_ARTICLE_LENGTH.toLocaleString('vi')} ký tự (hiện có {content.length.toLocaleString('vi')}).</p>}</div>
        <section className="kb-editor-preview" aria-labelledby="kb-preview-title"><h2 id="kb-preview-title">Xem trước</h2>
          <div className="kb-markdown">{content.trim() ? <KnowledgeMarkdown>{content}</KnowledgeMarkdown>
            : <p className="kb-caption">Bản xem trước sẽ hiện khi bạn nhập nội dung.</p>}</div>
        </section>
      </div>
      {action.error && <p className="kb-alert" role="alert">{action.error}</p>}
      {needsReview && <section className="kb-notice" aria-labelledby="kb-review-title">
        <h2 id="kb-review-title">Bài viết đã có phiên bản mới</h2>
        <p>Hãy kiểm tra phiên bản mới nhất trước khi lưu. {base
          ? 'Các trường bạn chưa sửa sẽ lấy giá trị mới nhất.'
          : 'Bản nháp cũ thiếu dữ liệu gốc để xác định các trường bạn đã sửa.'}</p>
        {!latest || !latestFields ? <button type="button" disabled={action.busy} onClick={reviewLatest}>Xem phiên bản mới nhất</button> : <>
          <p><strong>Phiên bản {latest.currentVersion} · {latest.title}</strong></p>
          <p>Danh mục {latest.category}{!!latest.tags?.length && ` · Thẻ ${latest.tags.join(', ')}`}</p>
          <div className="kb-markdown kb-review-content" role="region" aria-label="Nội dung phiên bản mới nhất" tabIndex={0}>
            <KnowledgeMarkdown>{latest.content ?? ''}</KnowledgeMarkdown>
          </div>
          {overwrites.length > 0 && <p id="kb-overwrite-fields" role="status">
            Khi lưu, bản nháp sẽ ghi đè các thay đổi trong phiên bản mới nhất ở các trường sau: {overwrites.join(', ')}.
          </p>}
          <button type="button" aria-describedby={overwrites.length ? 'kb-overwrite-fields' : undefined} onClick={() => {
            setFields(merged);
            setBase(latestFields);
            setBaseVersion(latest.currentVersion);
            setNeedsReview(false);
            setLatest(null);
            action.clearError();
          }}>{overwrites.length ? 'Giữ bản nháp cho các trường này' : 'Tiếp tục với bản nháp'}</button>
        </>}
      </section>}
      <footer className="kb-actions">
        {action.busy && <span className="kb-caption" role="status">{needsReview ? 'Đang tải phiên bản mới nhất…' : 'Đang lưu bài viết…'}</span>}
        <button type="button" disabled={action.busy} onClick={cancel}>Hủy</button>
        <button type="submit" className="kb-primary" disabled={!valid || needsReview || action.busy}>Lưu bài viết</button>
      </footer>
    </form>
    <dialog className="kb-dialog kb-discard" ref={discard} aria-labelledby="kb-discard-title">
      <h2 id="kb-discard-title">Bỏ thay đổi?</h2>
      <p>Thay đổi chưa lưu sẽ mất nếu bạn rời trang.</p>
      <footer><button onClick={() => discard.current?.close()}>Tiếp tục soạn</button>
        <button className="kb-primary" onClick={() => { clearDraft(); onCancel(); }}>Bỏ thay đổi</button></footer>
    </dialog>
  </>;
}
