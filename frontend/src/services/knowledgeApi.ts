import { apiClient } from '../lib/apiClient';
import {
  KnowledgeDocumentDto,
  PageResponse,
  RetrievedChunkDto,
} from '../types/api';

/**
 * Module 3: Knowledge Base API Service (SCRUM-37 - Lê Đặng Quý Phúc)
 * Aligned with Template 2 Section 3.3.3 & Section 5.2.5.
 */
export const knowledgeApi = {
  /**
   * UC-11 - Screen K05: Admin uploads PDF/TXT/MD file (<= 10 MiB) via multipart/form-data.
   * Returns 202 Accepted with document metadata in UPLOADED/PROCESSING status.
   */
  async uploadDocument(title: string, file: File): Promise<KnowledgeDocumentDto> {
    const formData = new FormData();
    formData.append('title', title);
    formData.append('file', file);
    return apiClient.post<KnowledgeDocumentDto>('/api/v1/knowledge/documents', formData);
  },

  /** UC-12 - Screen K04: List knowledge documents with 2-axis status (status + published) */
  async listDocuments(page = 0, size = 20): Promise<PageResponse<KnowledgeDocumentDto>> {
    return apiClient.getPage<KnowledgeDocumentDto>(
      `/api/v1/knowledge/documents?page=${page}&size=${size}`
    );
  },

  /** UC-12 & UC-13 - Screens K03, K06: Get single knowledge document metadata & chunks/details */
  async getDocument(documentId: string): Promise<KnowledgeDocumentDto> {
    return apiClient.get<KnowledgeDocumentDto>(`/api/v1/knowledge/documents/${documentId}`);
  },

  /** UC-12 & BR-22 - Screen K04/K06: Admin publishes a READY document (`published = true`) */
  async publishDocument(documentId: string): Promise<KnowledgeDocumentDto> {
    return apiClient.post<KnowledgeDocumentDto>(
      `/api/v1/knowledge/documents/${documentId}/publish`
    );
  },

  /** UC-12 & BR-23 - Screen K04/K06-Lưu trữ: Admin archives a document (`status = ARCHIVED, published = false`) */
  async archiveDocument(documentId: string): Promise<KnowledgeDocumentDto> {
    return apiClient.post<KnowledgeDocumentDto>(
      `/api/v1/knowledge/documents/${documentId}/archive`
    );
  },

  /** UC-11 - Screen K04/K06: Admin retries a FAILED ingestion job (max 3 attempts) */
  async retryIngestion(documentId: string): Promise<KnowledgeDocumentDto> {
    return apiClient.post<KnowledgeDocumentDto>(
      `/api/v1/knowledge/documents/${documentId}/retry`
    );
  },

  /** UC-13 - Screens K01, K02: Agent/Admin semantic search across READY + published=true chunks */
  async searchPublished(query: string, limit = 10): Promise<RetrievedChunkDto[]> {
    const params = new URLSearchParams({
      q: query,
      limit: String(limit),
    });
    return apiClient.get<RetrievedChunkDto[]>(`/api/v1/knowledge/search?${params.toString()}`);
  },
};
