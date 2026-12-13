import { apiClient, ApiClientError } from '../lib/apiClient';
import {
  CursorPageResponse,
  KnowledgeArticleRequest,
  KnowledgeDocumentDto,
  KnowledgeDocumentDetailDto,
  KnowledgeVersionDto,
  KnowledgeVotesDto,
  PageResponse,
  PublicArticleDto,
  RetrievedChunkDto,
} from '../types/api';

export const isArticleUnavailable = (error: unknown) =>
  error instanceof ApiClientError && (error.status === 403 || error.status === 404);

/**
 * Module 3: Knowledge Base API Service (SCRUM-37 - Nguyễn Đức Lãm)
 * Aligned with Template 2 Section 3.3.3 & Section 5.2.5.
 */
export const knowledgeApi = {
  /**
   * UC-11 - Screen K05: Admin uploads PDF/TXT/MD file (<= 10 MiB) via multipart/form-data.
   * Returns 202 Accepted with document metadata in UPLOADED/PROCESSING status.
   */
  async uploadDocument(title: string, file: File, signal?: AbortSignal): Promise<KnowledgeDocumentDto> {
    const formData = new FormData();
    formData.append('title', title);
    formData.append('file', file);
    return apiClient.post<KnowledgeDocumentDto>('/api/v1/knowledge/documents', formData, { signal });
  },

  /** UC-12 - Screen K04: List knowledge documents with 2-axis status (status + published) */
  async listDocuments(page = 0, size = 20, signal?: AbortSignal,
    filter: { category?: string; tag?: string } = {}): Promise<PageResponse<KnowledgeDocumentDto>> {
    const params = new URLSearchParams({ page: String(page), size: String(size) });
    if (filter.category) params.set('category', filter.category);
    if (filter.tag) params.set('tag', filter.tag);
    return apiClient.getPage<KnowledgeDocumentDto>(`/api/v1/knowledge/documents?${params.toString()}`, { signal });
  },

  /** UC-12 & UC-13 - Screens K03, K06: Get single knowledge document metadata & chunks/details */
  async getDocument(documentId: string, chunkPage = 0, chunkSize = 20, signal?: AbortSignal): Promise<KnowledgeDocumentDetailDto> {
    const params = new URLSearchParams({ chunkPage: String(chunkPage), chunkSize: String(chunkSize) });
    return apiClient.get<KnowledgeDocumentDetailDto>(`/api/v1/knowledge/documents/${documentId}?${params.toString()}`, { signal });
  },

  /** UC-12 & BR-22 - Screen K04/K06: Admin publishes a READY document (`published = true`) */
  async publishDocument(documentId: string, signal?: AbortSignal): Promise<KnowledgeDocumentDto> {
    return apiClient.post<KnowledgeDocumentDto>(
      `/api/v1/knowledge/documents/${documentId}/publish`, undefined, { signal }
    );
  },

  /** UC-12 & BR-23 - Screen K04/K06-Lưu trữ: Admin archives a document (`status = ARCHIVED, published = false`) */
  async archiveDocument(documentId: string, signal?: AbortSignal): Promise<KnowledgeDocumentDto> {
    return apiClient.post<KnowledgeDocumentDto>(
      `/api/v1/knowledge/documents/${documentId}/archive`, undefined, { signal }
    );
  },

  /** UC-11 - Screen K04/K06: Admin retries a FAILED ingestion job (max 3 attempts) */
  async retryIngestion(documentId: string, signal?: AbortSignal): Promise<KnowledgeDocumentDto> {
    return apiClient.post<KnowledgeDocumentDto>(
      `/api/v1/knowledge/documents/${documentId}/retry`, undefined, { signal }
    );
  },

  /** UC-13 - Screens K01, K02: Agent/Admin semantic search across READY + published=true chunks */
  async searchPublished(query: string, limit = 10, signal?: AbortSignal): Promise<RetrievedChunkDto[]> {
    const params = new URLSearchParams({
      q: query,
      limit: String(limit),
    });
    return apiClient.get<RetrievedChunkDto[]>(`/api/v1/knowledge/search?${params.toString()}`, { signal });
  },

  /** SCRUM-67: Admin writes a Markdown article on the web; it is indexed like an uploaded file. */
  async createArticle(payload: KnowledgeArticleRequest, signal?: AbortSignal): Promise<KnowledgeDocumentDto> {
    return apiClient.post<KnowledgeDocumentDto>('/api/v1/knowledge/articles', payload, { signal });
  },

  /** SCRUM-67: Saves a new version of a Markdown article. */
  async updateArticle(documentId: string, payload: KnowledgeArticleRequest, signal?: AbortSignal): Promise<KnowledgeDocumentDto> {
    return apiClient.put<KnowledgeDocumentDto>(`/api/v1/knowledge/articles/${documentId}`, payload, { signal });
  },

  /** SCRUM-67: Version history of a document. */
  async listVersions(documentId: string, signal?: AbortSignal): Promise<KnowledgeVersionDto[]> {
    return apiClient.get<KnowledgeVersionDto[]>(`/api/v1/knowledge/documents/${documentId}/versions`, { signal });
  },

  /** SCRUM-67: "Bài viết có hữu ích?" from any reader. Resolves to undefined when the server sends no totals (204). */
  async sendFeedback(documentId: string, helpful: boolean, signal?: AbortSignal): Promise<KnowledgeVotesDto | undefined> {
    return apiClient.post<KnowledgeVotesDto | undefined>(`/api/v1/knowledge/documents/${documentId}/feedback`, { helpful }, { signal });
  },

  async removeFeedback(documentId: string, signal?: AbortSignal): Promise<KnowledgeVotesDto | undefined> {
    return apiClient.delete<KnowledgeVotesDto | undefined>(`/api/v1/knowledge/documents/${documentId}/feedback`, { signal });
  },

  /** SCRUM-67: Published web articles for Hỏi đáp and ticket suggestions; an empty query lists the articles to start from. */
  async searchPublic(query: string, limit = 3, signal?: AbortSignal): Promise<PublicArticleDto[]> {
    const params = new URLSearchParams({ q: query, limit: String(limit) });
    return apiClient.get<PublicArticleDto[]>(`/api/v1/knowledge/public-search?${params.toString()}`, { signal });
  },

  /** Cursor-paginated public article browsing/search for infinite scroll in Hỏi đáp. */
  async searchPublicCursor(
    options: { query?: string; category?: string; cursor?: string; limit?: number },
    signal?: AbortSignal,
  ): Promise<CursorPageResponse<PublicArticleDto>> {
    const params = new URLSearchParams();
    if (options.query) params.set('q', options.query);
    if (options.category) params.set('category', options.category);
    if (options.cursor) params.set('cursor', options.cursor);
    params.set('limit', String(options.limit ?? 10));
    return apiClient.getCursorPage<PublicArticleDto>(`/api/v1/knowledge/public-search/cursor?${params.toString()}`, { signal });
  },
};
