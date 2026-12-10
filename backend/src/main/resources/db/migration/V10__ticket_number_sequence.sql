-- Seven or more decimal digits keep new numbers distinct from legacy six-character codes.
CREATE SEQUENCE ticket_number_seq START WITH 1000000;
SELECT setval('ticket_number_seq', GREATEST(1000000,
    COALESCE((SELECT max(substring(ticket_number from 4)::bigint) + 1
              FROM tickets WHERE ticket_number ~ '^HD-[0-9]{7,18}$'), 1000000)), false);

ALTER TABLE ai_suggestions ADD COLUMN ticket_version BIGINT;
