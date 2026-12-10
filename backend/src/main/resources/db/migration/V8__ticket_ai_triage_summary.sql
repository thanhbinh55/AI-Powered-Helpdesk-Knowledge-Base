ALTER TABLE tickets
    ADD COLUMN category VARCHAR(60),
    ADD COLUMN ai_summary TEXT,
    ADD COLUMN ai_summary_version BIGINT,
    ADD COLUMN recommended_agent_id UUID REFERENCES users(id) ON DELETE SET NULL,
    DROP CONSTRAINT chk_tickets_priority,
    ADD CONSTRAINT chk_tickets_priority CHECK (priority IN ('LOW', 'NORMAL', 'HIGH', 'URGENT'));
