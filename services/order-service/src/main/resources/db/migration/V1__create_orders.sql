CREATE TABLE orders (
    id             UUID PRIMARY KEY,
    customer_id    VARCHAR(64)  NOT NULL,
    offer_code     VARCHAR(32)  NOT NULL,
    street         VARCHAR(255) NOT NULL,
    postal_code    CHAR(5)      NOT NULL,
    city           VARCHAR(128) NOT NULL,
    status         VARCHAR(32)  NOT NULL,
    history        VARCHAR(512) NOT NULL,
    line_id        VARCHAR(64),
    invoice_id     VARCHAR(64),
    failure_reason VARCHAR(512),
    placed_at      TIMESTAMPTZ  NOT NULL,
    version        BIGINT       NOT NULL DEFAULT 0
);

CREATE INDEX idx_orders_status ON orders (status);
CREATE INDEX idx_orders_customer ON orders (customer_id);
