-- =============================================================================
-- V2__init_ticketing.sql
-- Module 2: Ticket Management (tickets, ticket_messages, ticket_events)
-- Synchronized 100% with Template 2 Section 4.1 & 4.2 (Tables 4.3, 4.4, 4.5)
-- Note: ticket_messages.source_suggestion_id FK & unique partial index are added in V5
-- =============================================================================

CREATE TABLE tickets (
    id                UUID         NOT NULL,
    ticket_number     VARCHAR(32)  NOT NULL,
    requester_id      UUID         NOT NULL,
    assigned_agent_id UUID         NULL,
    subject           VARCHAR(150) NOT NULL,
    status            VARCHAR(30)  NOT NULL,
    priority          VARCHAR(10)  NOT NULL DEFAULT 'NORMAL',
    version           BIGINT       NOT NULL DEFAULT 0,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at       TIMESTAMPTZ  NULL,
    closed_at         TIMESTAMPTZ  NULL,
    CONSTRAINT pk_tickets PRIMARY KEY (id),
    CONSTRAINT uq_tickets_ticket_number UNIQUE (ticket_number),
    CONSTRAINT fk_tickets_requester FOREIGN KEY (requester_id) REFERENCES users (id),
    CONSTRAINT fk_tickets_assigned_agent FOREIGN KEY (assigned_agent_id) REFERENCES users (id),
    CONSTRAINT chk_tickets_subject_len CHECK (char_length(subject) >= 5),
    CONSTRAINT chk_tickets_status CHECK (status IN ('OPEN', 'IN_PROGRESS', 'WAITING_CUSTOMER', 'RESOLVED', 'CLOSED')),
    CONSTRAINT chk_tickets_priority CHECK (priority IN ('LOW', 'NORMAL', 'HIGH'))
);

CREATE INDEX idx_tickets_requester_created ON tickets (requester_id, created_at DESC);
CREATE INDEX idx_tickets_agent_status_updated ON tickets (assigned_agent_id, status, updated_at DESC);
CREATE INDEX idx_tickets_status_created ON tickets (status, created_at DESC);

CREATE TABLE ticket_messages (
    id                   UUID        NOT NULL,
    ticket_id            UUID        NOT NULL,
    author_id            UUID        NOT NULL,
    body                 TEXT        NOT NULL,
    visibility           VARCHAR(10) NOT NULL,
    source_suggestion_id UUID        NULL,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_ticket_messages PRIMARY KEY (id),
    CONSTRAINT fk_ticket_messages_ticket FOREIGN KEY (ticket_id) REFERENCES tickets (id),
    CONSTRAINT fk_ticket_messages_author FOREIGN KEY (author_id) REFERENCES users (id),
    CONSTRAINT chk_ticket_messages_body_len CHECK (char_length(body) BETWEEN 1 AND 5000),
    CONSTRAINT chk_ticket_messages_visibility CHECK (visibility IN ('PUBLIC', 'INTERNAL'))
);

CREATE INDEX idx_ticket_messages_ticket_created ON ticket_messages (ticket_id, created_at, id);

CREATE TABLE ticket_events (
    id         UUID        NOT NULL,
    ticket_id  UUID        NOT NULL,
    actor_id   UUID        NULL,
    event_type VARCHAR(40) NOT NULL,
    old_value  JSONB       NULL,
    new_value  JSONB       NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_ticket_events PRIMARY KEY (id),
    CONSTRAINT fk_ticket_events_ticket FOREIGN KEY (ticket_id) REFERENCES tickets (id),
    CONSTRAINT fk_ticket_events_actor FOREIGN KEY (actor_id) REFERENCES users (id),
    CONSTRAINT chk_ticket_events_type CHECK (event_type IN (
        'TICKET_CREATED', 'CLAIMED', 'ASSIGNED', 'REASSIGNED', 'STATUS_CHANGED', 'PRIORITY_CHANGED'
    ))
);

CREATE INDEX idx_ticket_events_ticket_created ON ticket_events (ticket_id, created_at ASC);
