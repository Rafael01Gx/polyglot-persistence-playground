CREATE TABLE IF NOT EXISTS outbox (
    id BINARY(16) PRIMARY KEY,
    event_type VARCHAR(255) NOT NULL,
    payload LONGTEXT NOT NULL,
    occurred_at TIMESTAMP(6) NOT NULL,
    published_at TIMESTAMP(6)
);