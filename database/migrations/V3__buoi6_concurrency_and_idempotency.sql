-- ============================================================================
-- Prostore Database Schema Migration V3 (Buổi 06 - Concurrency & Idempotency)
-- Target: PostgreSQL 16+
-- ============================================================================

CREATE TABLE IF NOT EXISTS payment_events (
    id BIGSERIAL PRIMARY KEY,
    event_id VARCHAR(128) NOT NULL UNIQUE,
    order_id BIGINT NOT NULL REFERENCES orders(id) ON DELETE RESTRICT,
    provider VARCHAR(32) NOT NULL,
    amount NUMERIC(12,2) NOT NULL CHECK (amount >= 0),
    status VARCHAR(32) NOT NULL CHECK (status IN ('PROCESSED', 'IGNORED', 'FAILED')),
    processed_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_payment_events_order_id ON payment_events(order_id);
CREATE INDEX IF NOT EXISTS idx_payment_events_processed_at ON payment_events(processed_at DESC);

