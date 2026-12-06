import { apiClient } from '../lib/apiClient';
import {
  KnowledgeDocumentDto,
  KnowledgeDocumentDetailDto,
  PageResponse,
  RetrievedChunkDto,
} from '../types/api';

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
  async listDocuments(page = 0, size = 20, signal?: AbortSignal): Promise<PageResponse<KnowledgeDocumentDto>> {
    return apiClient.getPage<KnowledgeDocumentDto>(
      `/api/v1/knowledge/documents?page=${page}&size=${size}`, { signal }
    );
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
};
