ALTER TABLE users ADD COLUMN credential_version BIGINT NOT NULL DEFAULT 0;

CREATE TABLE identity_email_actions (
    purpose VARCHAR(16) NOT NULL,
    email VARCHAR(255) NOT NULL,
    token_hash CHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    full_name VARCHAR(120),
    user_id UUID REFERENCES users(id) ON DELETE CASCADE,
    credential_version BIGINT,
    PRIMARY KEY (purpose, email)
);
CREATE INDEX identity_email_actions_expiry ON identity_email_actions (expires_at);

CREATE TABLE identity_rate_limits (
    scope VARCHAR(40) NOT NULL,
    subject_key CHAR(64) NOT NULL,
    bucket BIGINT NOT NULL,
    hits INTEGER NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (scope, subject_key, bucket)
);
CREATE INDEX identity_rate_limits_expiry ON identity_rate_limits (expires_at);

ALTER TABLE auth_sessions ADD COLUMN family_id UUID;
UPDATE auth_sessions SET family_id = id;
ALTER TABLE auth_sessions ALTER COLUMN family_id SET NOT NULL;

CREATE TABLE identity_mail_usage (
    scope VARCHAR(16) NOT NULL,
    subject_key CHAR(64) NOT NULL,
    sent_at TIMESTAMPTZ NOT NULL DEFAULT statement_timestamp()
);
CREATE INDEX identity_mail_usage_subject ON identity_mail_usage (scope, subject_key, sent_at);
CREATE INDEX identity_mail_usage_expiry ON identity_mail_usage (sent_at);
