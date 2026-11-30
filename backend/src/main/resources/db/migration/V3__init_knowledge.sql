-- =============================================================================
-- V3__init_knowledge.sql
-- Module 3: Knowledge Base (pgvector extension, knowledge_documents,
--           knowledge_ingestion_jobs, knowledge_chunks)
-- Synchronized 100% with Template 2 Section 4.1 & 4.2 (Tables 4.6, 4.7, 4.8)
-- DEC-06: Google gemini-embedding-2 with 768 dimensions -> vector(768)
-- =============================================================================

CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE knowledge_documents (
    id                UUID         NOT NULL,
    title             VARCHAR(200) NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    storage_key       VARCHAR(500) NOT NULL,
    mime_type         VARCHAR(100) NOT NULL,
    size_bytes        BIGINT       NOT NULL,
    content_hash      VARCHAR(64)  NOT NULL,
    status            VARCHAR(20)  NOT NULL,
    published         BOOLEAN      NOT NULL DEFAULT FALSE,
    uploaded_by       UUID         NOT NULL,
    published_at      TIMESTAMPTZ  NULL,
    archived_at       TIMESTAMPTZ  NULL,
    failure_code      VARCHAR(100) NULL,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_knowledge_documents PRIMARY KEY (id),
    CONSTRAINT uq_knowledge_documents_storage_key UNIQUE (storage_key),
    CONSTRAINT fk_knowledge_documents_uploaded_by FOREIGN KEY (uploaded_by) REFERENCES users (id),
    CONSTRAINT chk_knowledge_documents_size CHECK (size_bytes > 0 AND size_bytes <= 10485760),
    CONSTRAINT chk_knowledge_documents_status CHECK (status IN ('UPLOADED', 'PROCESSING', 'READY', 'FAILED', 'ARCHIVED')),
    CONSTRAINT chk_knowledge_documents_archived_unpublished CHECK (status != 'ARCHIVED' OR published = FALSE)
);

CREATE TABLE knowledge_ingestion_jobs (
    id              UUID         NOT NULL,
    document_id     UUID         NOT NULL,
    status          VARCHAR(20)  NOT NULL,
    attempts        INT          NOT NULL DEFAULT 0,
    max_attempts    INT          NOT NULL DEFAULT 3,
    next_run_at     TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    locked_until    TIMESTAMPTZ  NULL,
    lease_token     UUID         NULL,
    last_error_code VARCHAR(100) NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_knowledge_ingestion_jobs PRIMARY KEY (id),
    CONSTRAINT fk_knowledge_ingestion_jobs_document FOREIGN KEY (document_id) REFERENCES knowledge_documents (id),
    CONSTRAINT chk_knowledge_ingestion_jobs_status CHECK (status IN ('PENDING', 'RUNNING', 'COMPLETED', 'FAILED'))
);

CREATE UNIQUE INDEX idx_ingestion_one_active_job
    ON knowledge_ingestion_jobs (document_id)
    WHERE status IN ('PENDING', 'RUNNING');

CREATE TABLE knowledge_chunks (
    id          UUID        NOT NULL,
    document_id UUID        NOT NULL,
    chunk_index INT         NOT NULL,
    page_number INT         NULL,
    content     TEXT        NOT NULL,
    embedding   vector(768) NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_knowledge_chunks PRIMARY KEY (id),
    CONSTRAINT uq_knowledge_chunks_doc_index UNIQUE (document_id, chunk_index),
    CONSTRAINT fk_knowledge_chunks_document FOREIGN KEY (document_id) REFERENCES knowledge_documents (id),
    CONSTRAINT chk_knowledge_chunks_index CHECK (chunk_index >= 0)
);
