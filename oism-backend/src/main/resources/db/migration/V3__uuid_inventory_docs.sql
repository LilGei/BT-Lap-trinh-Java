CREATE TABLE IF NOT EXISTS inv_receipts (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id     UUID NOT NULL REFERENCES tenants(id),
    branch_id     UUID NOT NULL REFERENCES branches(id),
    code          VARCHAR(50) NOT NULL,
    supplier_name VARCHAR(255),
    note          TEXT,
    status        VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    total_amount  NUMERIC(18,2) NOT NULL DEFAULT 0,
    created_by    UUID,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    confirmed_at  TIMESTAMPTZ
);

CREATE TABLE IF NOT EXISTS inv_receipt_items (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    receipt_id   UUID NOT NULL REFERENCES inv_receipts(id) ON DELETE CASCADE,
    sku_id       UUID NOT NULL REFERENCES product_variants(id),
    quantity     INT NOT NULL CHECK (quantity > 0),
    import_price NUMERIC(18,4) NOT NULL CHECK (import_price >= 0)
);

CREATE TABLE IF NOT EXISTS inv_transfers (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id      UUID NOT NULL REFERENCES tenants(id),
    from_branch_id UUID NOT NULL REFERENCES branches(id),
    to_branch_id   UUID NOT NULL REFERENCES branches(id),
    code           VARCHAR(50) NOT NULL,
    note           TEXT,
    status         VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    created_by     UUID,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    dispatched_at  TIMESTAMPTZ,
    received_at    TIMESTAMPTZ
);

CREATE TABLE IF NOT EXISTS inv_transfer_items (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    transfer_id UUID NOT NULL REFERENCES inv_transfers(id) ON DELETE CASCADE,
    sku_id      UUID NOT NULL REFERENCES product_variants(id),
    quantity    INT NOT NULL CHECK (quantity > 0)
);

CREATE TABLE IF NOT EXISTS inv_stocktakes (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id    UUID NOT NULL REFERENCES tenants(id),
    branch_id    UUID NOT NULL REFERENCES branches(id),
    code         VARCHAR(50) NOT NULL,
    note         TEXT,
    status       VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS',
    created_by   UUID,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at TIMESTAMPTZ
);

CREATE TABLE IF NOT EXISTS inv_stocktake_items (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    stocktake_id UUID NOT NULL REFERENCES inv_stocktakes(id) ON DELETE CASCADE,
    sku_id       UUID NOT NULL REFERENCES product_variants(id),
    counted_qty  INT NOT NULL CHECK (counted_qty >= 0),
    system_qty   INT,
    diff         INT
);