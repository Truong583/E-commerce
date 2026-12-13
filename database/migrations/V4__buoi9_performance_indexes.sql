-- ==============================================================================
-- Prostore Performance Indexes (Buổi 09)
-- Target: Eliminates Seq Scans & in-memory sorts on 5,000+ rows for catalog,
--         order reporting, and filtered audit log queries.
-- ==============================================================================

CREATE INDEX IF NOT EXISTS idx_products_active_price_id
    ON products (active, price ASC, id ASC);

CREATE INDEX IF NOT EXISTS idx_products_active_cat_created_id
    ON products (active, category_id, created_at DESC, id DESC);

CREATE INDEX IF NOT EXISTS idx_products_active_type_created_id
    ON products (active, product_type, created_at DESC, id DESC);

CREATE INDEX IF NOT EXISTS idx_orders_created_status_total
    ON orders (created_at, status, is_paid, total_price);

CREATE INDEX IF NOT EXISTS idx_audit_logs_action_entity_created_id
    ON audit_logs (action, entity_type, created_at DESC, id DESC);

