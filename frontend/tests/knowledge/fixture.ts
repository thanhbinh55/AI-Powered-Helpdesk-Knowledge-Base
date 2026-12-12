import { expect, Page, Route } from '@playwright/test';
import type { KnowledgeArticleRequest, KnowledgeDocumentDetailDto, KnowledgeVersionDto, RetrievedChunkDto, UserRole } from '../../src/types/api';

/** Full documents back the fixture; the HTTP boundary still returns actual paginated responses. */
export function documentFixture(id = 'policy', changes: Partial<KnowledgeDocumentDetailDto> = {}): KnowledgeDocumentDetailDto {
  const chunks = Array.from({ length: 6 }, (_, index) => ({ id: `${id}-chunk-${index}`, chunkIndex: index,
    pageNumber: Math.floor(index / 2) + 1, content: `Đoạn ${index + 1}: Chính sách bảo hành tivi và đổi trả trong 7 ngày.` }));
  return { id, title: 'Chính sách bảo hành tivi', originalFilename: 'bao-hanh-tivi.pdf', mimeType: 'application/pdf',
    sizeBytes: 1_200_000, status: 'READY', published: false, uploadedBy: 'admin',
    createdAt: '2026-12-06T08:00:00Z', updatedAt: '2026-12-06T08:00:00Z',
    chunks, chunkCount: chunks.length, chunkPage: { number: 0, size: 4, totalElements: chunks.length, totalPages: 2 },
    attempts: 1, maxAttempts: 3, ...changes };
}

export function searchFixture(document: KnowledgeDocumentDetailDto, index = 0): RetrievedChunkDto {
  const chunk = document.chunks[index];
  return { chunkId: chunk.id, documentId: document.id, documentTitle: document.title, chunkIndex: chunk.chunkIndex,
    pageNumber: chunk.pageNumber, excerpt: chunk.content, similarityScore: 0.91, category: document.category, tags: document.tags };
}

/** Installs authenticated HTTP fixtures without replacing the React view or API client. */
export async function knowledgeFixture(page: Page, role: UserRole = 'ADMIN', initial = [documentFixture()]) {
  const user = { id: role.toLowerCase(), email: 'fixture@example.test', fullName: 'Người kiểm thử', role,
    enabled: true, createdAt: '2026-12-06T08:00:00Z' };
  const state = {
    documents: structuredClone(initial), calls: [] as { method: string; url: URL; body: string }[],
    searchResults: null as RetrievedChunkDto[] | null,
    versions: [] as KnowledgeVersionDto[],
    handle: null as ((route: Route, url: URL) => Promise<boolean>) | null,
    autoIngest: true, errors: [] as string[],
  };
  const ingestReads = new Map<string, number>();
  page.on('pageerror', error => state.errors.push(error.message));
  const envelope = (route: Route, data: unknown, status = 200) => route.fulfill({ status, json: { data } });
  const fail = (route: Route, status: number, code: string, message: string) => route.fulfill({ status, json: { error: { code, message } } });
  await page.route('**/api/v1/**', async route => {
    const request = route.request();
    const url = new URL(request.url());
    const path = url.pathname;
    const method = request.method();
    if (path === '/api/v1/auth/refresh') return envelope(route, { accessToken: 'fixture-only', expiresInSeconds: 900, user });
    if (path === '/api/v1/users/me') return envelope(route, user);
    if (path === '/api/v1/tickets/cursor') return route.fulfill({
      json: { data: [], page: { size: 12, hasNext: false, nextCursor: null, totalElements: 0 } },
    });
    if (path === '/api/v1/tickets' || path === '/api/v1/admin/agents') return route.fulfill({
      json: { data: [], page: { number: 0, size: 20, totalElements: 0, totalPages: 0 } },
    });
    if (!path.startsWith('/api/v1/knowledge/')) {
      state.errors.push(`Unexpected API: ${method} ${path}`);
      return fail(route, 404, 'NOT_FOUND', 'Unknown fixture');
    }
    state.calls.push({ method, url, body: request.postDataBuffer()?.toString('utf8') || '' });
    if (await state.handle?.(route, url)) return;
    if (path.endsWith('/public-search/cursor')) {
      const list = state.documents
        .filter(document => document.status === 'READY' && document.published)
        .map(document => ({
          documentId: document.id,
          title: document.title,
          excerpt: document.chunks[0]?.content ?? '',
          category: document.category,
          tags: document.tags ?? [],
          viewCount: document.viewCount ?? 0,
          updatedAt: document.updatedAt,
          helpfulCount: document.helpfulCount ?? 0,
          notHelpfulCount: document.notHelpfulCount ?? 0,
          myVote: document.myVote ?? null,
        }));
      return route.fulfill({ json: { data: list, page: { size: 10, hasNext: false, nextCursor: null, totalElements: list.length } } });
    }
    if (path.endsWith('/search')) return envelope(route, state.searchResults ?? state.documents
      .filter(document => document.status === 'READY' && document.published).map(document => searchFixture(document)));
    if (path === '/api/v1/knowledge/documents' && method === 'GET') {
      const pageIndex = Number(url.searchParams.get('page'));
      const size = Number(url.searchParams.get('size'));
      const category = url.searchParams.get('category');
      const tag = url.searchParams.get('tag');
      const filtered = state.documents.filter(document => (!category || document.category === category) &&
        (!tag || document.tags?.some(value => value.toLowerCase() === tag.toLowerCase())));
      return route.fulfill({ json: { data: filtered.slice(pageIndex * size, (pageIndex + 1) * size),
        page: { number: pageIndex, size, totalElements: filtered.length, totalPages: Math.ceil(filtered.length / size) } } });
    }
    if (path === '/api/v1/knowledge/documents' && method === 'POST') {
      expect(request.headers()['content-type']).toContain('multipart/form-data; boundary=');
      const document = documentFixture('uploaded', { title: 'Tài liệu vừa tải lên', status: 'UPLOADED',
        published: false, attempts: 0, originalFilename: 'policy.md', mimeType: 'text/markdown' });
      state.documents.unshift(document);
      ingestReads.set(document.id, 0);
      return envelope(route, document, 202);
    }
    if (path === '/api/v1/knowledge/articles' && method === 'POST') {
      const article = request.postDataJSON() as KnowledgeArticleRequest;
      const document = documentFixture('article', { originalFilename: 'article.md', mimeType: 'text/markdown', ...article });
      state.documents.unshift(document);
      return envelope(route, document, 201);
    }
    if (path.startsWith('/api/v1/knowledge/articles/') && method === 'PUT') {
      const document = state.documents.find(item => path.endsWith(`/${item.id}`));
      if (!document) return fail(route, 404, 'NOT_FOUND', 'Không tìm thấy bài viết');
      const { expectedVersion, ...article } = request.postDataJSON() as KnowledgeArticleRequest;
      const currentVersion = document.currentVersion ?? 1;
      if (expectedVersion != null && expectedVersion !== currentVersion) {
        return fail(route, 409, 'CONFLICT', `Bài viết đã được cập nhật lên phiên bản ${currentVersion}. Vui lòng tải lại.`);
      }
      Object.assign(document, article, { currentVersion: currentVersion + 1 });
      return envelope(route, document);
    }
    const match = path.match(/\/documents\/([^/]+)(?:\/(publish|archive|retry|versions|feedback))?$/);
    const document = state.documents.find(item => item.id === match?.[1]);
    if (!document) return fail(route, 404, 'NOT_FOUND', 'Tài liệu không còn khả dụng');
    if (match?.[2] === 'versions' && method === 'GET') return envelope(route, state.versions);
    if (match?.[2] === 'feedback' && method === 'POST') return route.fulfill({ status: 204 });
    if (method === 'POST') {
      if (match?.[2] === 'publish') document.published = true;
      if (match?.[2] === 'archive') Object.assign(document, { status: 'ARCHIVED', published: false, archivedAt: '2026-12-06T09:00:00Z' });
      if (match?.[2] === 'retry') {
        if (document.attempts >= 3) return fail(route, 409, 'INGESTION_ATTEMPTS_EXHAUSTED', 'Đã hết số lần thử xử lý tài liệu');
        document.status = 'PROCESSING';
        ingestReads.set(document.id, 0);
      }
      return envelope(route, document);
    }
    if (role === 'AGENT' && (document.status !== 'READY' || !document.published)) {
      return fail(route, 404, 'NOT_FOUND', 'Tài liệu không còn khả dụng');
    }
    if (state.autoIngest && ingestReads.has(document.id)) {
      const reads = ingestReads.get(document.id)! + 1;
      ingestReads.set(document.id, reads);
      if (reads === 1) { document.status = 'PROCESSING'; document.attempts++; }
      else if (reads >= 3) document.status = 'READY';
    }
    const number = Number(url.searchParams.get('chunkPage'));
    const size = Number(url.searchParams.get('chunkSize'));
    return envelope(route, { ...document, chunks: document.chunks.slice(number * size, (number + 1) * size),
      chunkPage: { number, size, totalElements: document.chunkCount, totalPages: Math.ceil(document.chunkCount / size) } });
  });
  await page.goto('/');
  await page.locator('.shell').waitFor();
  const menu = page.getByRole('button', { name: 'Mở menu', exact: true });
  if (await menu.isVisible()) await menu.click();
  await page.getByRole('button', { name: 'Kho chính sách', exact: true }).click();
  return state;
}
