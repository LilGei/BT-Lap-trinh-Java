-- 1. Đổi stock_levels thành stock_balances
ALTER TABLE IF EXISTS stock_levels RENAME TO stock_balances;

-- 2. Bổ sung cột is_active (tự động đồng bộ với cột active của JPA)
ALTER TABLE branches
    ADD COLUMN IF NOT EXISTS is_active BOOLEAN GENERATED ALWAYS AS (active) STORED;

ALTER TABLE product_variants
    ADD COLUMN IF NOT EXISTS is_active BOOLEAN GENERATED ALWAYS AS (active) STORED;

-- 3. Đồng bộ cột bảng orders
ALTER TABLE orders RENAME COLUMN code TO order_code;
ALTER TABLE orders RENAME COLUMN total TO total_amount;
ALTER TABLE orders ADD COLUMN IF NOT EXISTS confirmed_at TIMESTAMPTZ;

-- 4. Bổ sung cột subtotal tự động tính cho order_items
ALTER TABLE order_items
    ADD COLUMN IF NOT EXISTS subtotal NUMERIC(18,2) GENERATED ALWAYS AS (quantity * unit_price) STORED;

-- 5. Cho phép cột reason trong inventory_transactions nhận NULL
ALTER TABLE inventory_transactions ALTER COLUMN reason DROP NOT NULL;

-- 6. Đồng bộ cột webhook_events (external_order_id & processed_at)
ALTER TABLE webhook_events RENAME COLUMN external_event_id TO external_order_id;
ALTER TABLE webhook_events ADD COLUMN IF NOT EXISTS processed_at TIMESTAMPTZ;

-- 7. Tạo bảng payments phục vụ POS checkout và hủy đơn
CREATE TABLE IF NOT EXISTS payments (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id  UUID NOT NULL REFERENCES tenants(id),
    order_id   UUID NOT NULL REFERENCES orders(id),
    method     VARCHAR(20) NOT NULL,
    amount     NUMERIC(18,2) NOT NULL DEFAULT 0,
    status     VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    paid_at    TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS ix_payments_order ON payments (tenant_id, order_id);