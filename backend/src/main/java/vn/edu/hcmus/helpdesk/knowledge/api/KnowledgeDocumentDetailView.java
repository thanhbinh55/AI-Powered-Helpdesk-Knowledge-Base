package vn.edu.hcmus.helpdesk.knowledge.api;

/** Role-specific detail projection returned by {@code GET /api/v1/knowledge/documents/{id}}. */
public sealed interface KnowledgeDocumentDetailView
        permits KnowledgeDocumentDetailDto, AgentDocumentDetailDto, CustomerArticleDetailDto {
}
