-- =============================================================================
-- V4__init_ai.sql
-- Module 4: AI Assistance (ai_suggestions, ai_suggestion_sources)
-- Synchronized 100% with Template 2 Section 4.1 & 4.2 (Tables 4.9, 4.10)
-- =============================================================================

CREATE TABLE ai_suggestions (
    id             UUID         NOT NULL,
    ticket_id      UUID         NOT NULL,
    requested_by   UUID         NOT NULL,
    status         VARCHAR(30)  NOT NULL,
    suggested_text TEXT         NULL,
    model_name     VARCHAR(120) NULL,
    prompt_version VARCHAR(50)  NOT NULL,
    latency_ms     INT          NULL,
    error_code     VARCHAR(100) NULL,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    applied_at     TIMESTAMPTZ  NULL,
    CONSTRAINT pk_ai_suggestions PRIMARY KEY (id),
    CONSTRAINT fk_ai_suggestions_ticket FOREIGN KEY (ticket_id) REFERENCES tickets (id),
    CONSTRAINT fk_ai_suggestions_requested_by FOREIGN KEY (requested_by) REFERENCES users (id),
    CONSTRAINT chk_ai_suggestions_status CHECK (status IN (
        'GENERATED', 'INSUFFICIENT_EVIDENCE', 'FAILED', 'APPLIED', 'DISCARDED'
    ))
);

CREATE INDEX idx_ai_suggestions_ticket_created ON ai_suggestions (ticket_id, created_at DESC);

CREATE TABLE ai_suggestion_sources (
    id                      UUID             NOT NULL,
    suggestion_id           UUID             NOT NULL,
    chunk_id                UUID             NOT NULL,
    citation_order          INT              NOT NULL,
    score                   DOUBLE PRECISION NULL,
    document_title_snapshot VARCHAR(200)     NOT NULL,
    excerpt_snapshot        TEXT             NOT NULL,
    page_number_snapshot    INT              NULL,
    CONSTRAINT pk_ai_suggestion_sources PRIMARY KEY (id),
    CONSTRAINT fk_ai_suggestion_sources_suggestion FOREIGN KEY (suggestion_id) REFERENCES ai_suggestions (id),
    CONSTRAINT fk_ai_suggestion_sources_chunk FOREIGN KEY (chunk_id) REFERENCES knowledge_chunks (id),
    CONSTRAINT chk_ai_suggestion_sources_order CHECK (citation_order >= 1)
);
