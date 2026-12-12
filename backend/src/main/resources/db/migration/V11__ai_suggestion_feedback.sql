CREATE TABLE ai_suggestion_feedback (
    id            UUID        NOT NULL,
    suggestion_id UUID        NOT NULL,
    agent_id      UUID        NOT NULL,
    rating        VARCHAR(20) NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_ai_suggestion_feedback PRIMARY KEY (id),
    CONSTRAINT fk_ai_suggestion_feedback_suggestion FOREIGN KEY (suggestion_id) REFERENCES ai_suggestions (id) ON DELETE CASCADE,
    CONSTRAINT fk_ai_suggestion_feedback_agent FOREIGN KEY (agent_id) REFERENCES users (id),
    CONSTRAINT chk_ai_suggestion_feedback_rating CHECK (rating IN ('HELPFUL', 'NOT_HELPFUL')),
    CONSTRAINT uq_ai_suggestion_feedback_suggestion_agent UNIQUE (suggestion_id, agent_id)
);

CREATE INDEX idx_ai_suggestion_feedback_suggestion ON ai_suggestion_feedback (suggestion_id);
