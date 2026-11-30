-- =============================================================================
-- V5__add_ticket_message_suggestion_fk.sql
-- Cross-module constraint between ticket_messages (V2) and ai_suggestions (V4)
-- Synchronized 100% with Template 2 Section 4.1 & Table 4.4
-- =============================================================================

ALTER TABLE ticket_messages
    ADD CONSTRAINT fk_ticket_messages_source_suggestion
        FOREIGN KEY (source_suggestion_id) REFERENCES ai_suggestions (id);

CREATE UNIQUE INDEX idx_msg_source_suggestion_unique
    ON ticket_messages (source_suggestion_id)
    WHERE source_suggestion_id IS NOT NULL;
