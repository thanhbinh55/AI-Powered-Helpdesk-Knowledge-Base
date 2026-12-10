-- SCRUM-69: Web-authored articles, immutable versions, per-user votes and keyword search.
-- Keep the V3 storage constraints and UNIQUE(document_id, chunk_index) unchanged.

ALTER TABLE knowledge_documents
    ADD COLUMN category VARCHAR(100),
    ADD COLUMN tags TEXT[] NOT NULL DEFAULT '{}',
    ADD COLUMN source_type VARCHAR(20) NOT NULL DEFAULT 'UPLOAD',
    ADD COLUMN markdown_content TEXT,
    ADD COLUMN current_version INT NOT NULL DEFAULT 1,
    ADD COLUMN view_count BIGINT NOT NULL DEFAULT 0,
    ADD CONSTRAINT chk_knowledge_documents_source_type CHECK (source_type IN ('UPLOAD', 'WEB_EDITOR')),
    ADD CONSTRAINT chk_knowledge_documents_source_content CHECK (
        (source_type = 'UPLOAD' AND markdown_content IS NULL)
        OR (source_type = 'WEB_EDITOR' AND markdown_content IS NOT NULL AND length(btrim(markdown_content)) > 0)
    ),
    ADD CONSTRAINT chk_knowledge_documents_current_version CHECK (current_version >= 1),
    ADD CONSTRAINT chk_knowledge_documents_view_count CHECK (view_count >= 0);

CREATE TABLE knowledge_document_versions (
    id UUID NOT NULL,
    document_id UUID NOT NULL,
    version_no INT NOT NULL,
    title VARCHAR(200) NOT NULL,
    markdown_content TEXT NOT NULL,
    edited_by UUID NOT NULL,
    published_at TIMESTAMPTZ NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_knowledge_document_versions PRIMARY KEY (id),
    CONSTRAINT fk_knowledge_document_versions_document FOREIGN KEY (document_id) REFERENCES knowledge_documents (id),
    CONSTRAINT fk_knowledge_document_versions_editor FOREIGN KEY (edited_by) REFERENCES users (id),
    CONSTRAINT uq_knowledge_document_versions_number UNIQUE (document_id, version_no),
    CONSTRAINT chk_knowledge_document_versions_number CHECK (version_no >= 1)
);

CREATE TABLE knowledge_document_feedback (
    document_id UUID NOT NULL,
    user_id UUID NOT NULL,
    helpful BOOLEAN NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_knowledge_document_feedback PRIMARY KEY (document_id, user_id),
    CONSTRAINT fk_knowledge_document_feedback_document FOREIGN KEY (document_id) REFERENCES knowledge_documents (id),
    CONSTRAINT fk_knowledge_document_feedback_user FOREIGN KEY (user_id) REFERENCES users (id)
);

ALTER TABLE knowledge_chunks
    ADD COLUMN document_version INT NOT NULL DEFAULT 1,
    ADD CONSTRAINT chk_knowledge_chunks_document_version CHECK (document_version >= 1);

CREATE INDEX idx_knowledge_chunks_content_fts
    ON knowledge_chunks USING GIN (to_tsvector('simple'::regconfig, content));

CREATE INDEX idx_knowledge_documents_title_fts
    ON knowledge_documents USING GIN (to_tsvector('simple'::regconfig, title));

CREATE INDEX idx_knowledge_ingestion_jobs_doc_created
    ON knowledge_ingestion_jobs (document_id, created_at DESC);

CREATE INDEX idx_knowledge_chunks_doc_ver_idx
    ON knowledge_chunks (document_id, document_version, chunk_index);

CREATE INDEX idx_knowledge_documents_public_listing
    ON knowledge_documents (updated_at DESC, id)
    WHERE source_type = 'WEB_EDITOR' AND status = 'READY' AND published = true;

CREATE INDEX idx_knowledge_chunks_embedding_hnsw
    ON knowledge_chunks USING hnsw (embedding vector_cosine_ops);
