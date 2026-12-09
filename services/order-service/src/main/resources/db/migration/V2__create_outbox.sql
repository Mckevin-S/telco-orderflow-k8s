CREATE TABLE outbox_messages (
    id           UUID PRIMARY KEY,
    aggregate_id UUID          NOT NULL,
    message_type VARCHAR(64)   NOT NULL,
    payload      VARCHAR(4000) NOT NULL,
    created_at   TIMESTAMPTZ   NOT NULL,
    published_at TIMESTAMPTZ,
    attempts     INT           NOT NULL DEFAULT 0
);

-- Index partiel : le relais ne parcourt que les messages en attente.
CREATE INDEX idx_outbox_pending ON outbox_messages (created_at) WHERE published_at IS NULL;
CREATE INDEX idx_outbox_aggregate ON outbox_messages (aggregate_id, created_at);
