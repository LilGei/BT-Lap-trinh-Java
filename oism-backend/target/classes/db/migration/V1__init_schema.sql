-- ============ 1. TENANT / AUTH / RBAC (BE1) ============
CREATE TABLE IF NOT EXISTS tenants (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(200) NOT NULL,
    domain      VARCHAR(200) UNIQUE,
    status      VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS roles (
    id   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(30) NOT NULL UNIQUE
);

INSERT INTO roles (name) VALUES ('OWNER'), ('STAFF'), ('CASHIER')
ON CONFLICT (name) DO NOTHING;

CREATE TABLE IF NOT EXISTS users (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id     UUID NOT NULL REFERENCES tenants(id),
    role_id       UUID NOT NULL REFERENCES roles(id),
    email         VARCHAR(255),
    phone         VARCHAR(30),
    password_hash VARCHAR(100) NOT NULL,
    full_name     VARCHAR(200) NOT NULL,
    status        VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX IF NOT EXISTS ux_users_email ON users (lower(email)) WHERE email IS NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS ux_users_phone ON users (phone) WHERE phone IS NOT NULL;
CREATE INDEX IF NOT EXISTS ix_users_tenant ON users (tenant_id);

CREATE TABLE IF NOT EXISTS branches (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id  UUID NOT NULL REFERENCES tenants(id),
    code       VARCHAR(50)  NOT NULL,
    name       VARCHAR(200) NOT NULL,
    address    VARCHAR(500),
    type       VARCHAR(20)  NOT NULL DEFAULT 'STORE',
    active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, code)
);

CREATE TABLE IF NOT EXISTS user_branches (
    id        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id   UUID NOT NULL REFERENCES users(id),
    branch_id UUID NOT NULL REFERENCES branches(id),
    UNIQUE (user_id, branch_id)
);

CREATE TABLE IF NOT EXISTS refresh_tokens (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id  UUID NOT NULL REFERENCES tenants(id),
    user_id    UUID NOT NULL REFERENCES users(id),
    token_hash VARCHAR(128) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ  NOT NULL,
    revoked    BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- ============ 2. PRODUCT CATALOG (BE1) ============
CREATE TABLE IF NOT EXISTS categories (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id  UUID NOT NULL REFERENCES tenants(id),
    parent_id  UUID REFERENCES categories(id),
    name       VARCHAR(200) NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS ix_categories_tenant ON categories (tenant_id, parent_id);

CREATE TABLE IF NOT EXISTS brands (
    id        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    name      VARCHAR(200) NOT NULL,
    UNIQUE (tenant_id, name)
);

CREATE TABLE IF NOT EXISTS products (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id    UUID NOT NULL REFERENCES tenants(id),
    category_id  UUID REFERENCES categories(id),
    brand_id     UUID REFERENCES brands(id),
    name         VARCHAR(300) NOT NULL,
    description  TEXT,
    has_variants BOOLEAN      NOT NULL DEFAULT FALSE,
    active       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS ix_products_tenant ON products (tenant_id, name);

CREATE TABLE IF NOT EXISTS product_variants (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id            UUID NOT NULL REFERENCES tenants(id),
    product_id           UUID NOT NULL REFERENCES products(id),
    sku_code             VARCHAR(80)   NOT NULL,
    color                VARCHAR(100),
    size                 VARCHAR(100),
    current_average_cost NUMERIC(18,4) NOT NULL DEFAULT 0,
    retail_price         NUMERIC(18,2) NOT NULL DEFAULT 0,
    wholesale_price      NUMERIC(18,2) NOT NULL DEFAULT 0,
    reorder_threshold    NUMERIC(18,2) NOT NULL DEFAULT 0,
    active               BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at           TIMESTAMPTZ   NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, sku_code)
);
CREATE INDEX IF NOT EXISTS ix_variants_product ON product_variants (tenant_id, product_id);

CREATE TABLE IF NOT EXISTS barcodes (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id  UUID NOT NULL REFERENCES tenants(id),
    sku_id     UUID NOT NULL REFERENCES product_variants(id),
    code       VARCHAR(100) NOT NULL,
    type       VARCHAR(20)  NOT NULL DEFAULT 'CODE128',
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, code)
);

-- ============ 3. INVENTORY & COGS LEDGER (BE2) ============
CREATE TABLE IF NOT EXISTS product_skus (
    id           BIGSERIAL PRIMARY KEY,
    tenant_id    BIGINT NOT NULL,
    sku_code     VARCHAR(80),
    name         VARCHAR(255),
    average_cost NUMERIC(19,4) NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS branch_inventory (
    id        BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    branch_id BIGINT NOT NULL,
    sku_id    BIGINT NOT NULL,
    on_hand   INT NOT NULL DEFAULT 0 CHECK (on_hand >= 0),
    reserved  INT NOT NULL DEFAULT 0 CHECK (reserved >= 0),
    UNIQUE (tenant_id, branch_id, sku_id)
);

CREATE TABLE IF NOT EXISTS inventory_ledger (
    id             BIGSERIAL PRIMARY KEY,
    tenant_id      BIGINT NOT NULL,
    branch_id      BIGINT NOT NULL,
    sku_id         BIGINT NOT NULL,
    type           VARCHAR(8)  NOT NULL,
    reason         VARCHAR(32) NOT NULL,
    quantity       INT NOT NULL CHECK (quantity > 0),
    balance_after  INT NOT NULL CHECK (balance_after >= 0),
    reference_type VARCHAR(32),
    reference_id   BIGINT,
    created_by     BIGINT,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS ix_ledger_tenant_created ON inventory_ledger (tenant_id, created_at);
CREATE INDEX IF NOT EXISTS ix_ledger_tenant_sku     ON inventory_ledger (tenant_id, sku_id);

CREATE OR REPLACE FUNCTION trg_ledger_append_only() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'inventory_ledger is append-only';
END; $$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS ledger_no_mutation ON inventory_ledger;
CREATE TRIGGER ledger_no_mutation BEFORE UPDATE OR DELETE ON inventory_ledger
    FOR EACH ROW EXECUTE FUNCTION trg_ledger_append_only();

CREATE TABLE IF NOT EXISTS purchase_receipt (
    id            BIGSERIAL PRIMARY KEY,
    tenant_id     BIGINT NOT NULL,
    branch_id     BIGINT NOT NULL,
    supplier_name VARCHAR(255),
    note          TEXT,
    status        VARCHAR(16) NOT NULL,
    created_by    BIGINT,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    confirmed_at  TIMESTAMPTZ
);

CREATE TABLE IF NOT EXISTS purchase_receipt_item (
    id           BIGSERIAL PRIMARY KEY,
    receipt_id   BIGINT NOT NULL REFERENCES purchase_receipt(id),
    sku_id       BIGINT NOT NULL,
    quantity     INT NOT NULL CHECK (quantity > 0),
    import_price NUMERIC(18,4) NOT NULL CHECK (import_price >= 0)
);

CREATE TABLE IF NOT EXISTS stock_transfer (
    id             BIGSERIAL PRIMARY KEY,
    tenant_id      BIGINT NOT NULL,
    from_branch_id BIGINT NOT NULL,
    to_branch_id   BIGINT NOT NULL,
    note           TEXT,
    status         VARCHAR(16) NOT NULL,
    created_by     BIGINT,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    dispatched_at  TIMESTAMPTZ,
    received_at    TIMESTAMPTZ
);

CREATE TABLE IF NOT EXISTS stock_transfer_item (
    id          BIGSERIAL PRIMARY KEY,
    transfer_id BIGINT NOT NULL REFERENCES stock_transfer(id),
    sku_id      BIGINT NOT NULL,
    quantity    INT NOT NULL CHECK (quantity > 0)
);

CREATE TABLE IF NOT EXISTS stocktake (
    id           BIGSERIAL PRIMARY KEY,
    tenant_id    BIGINT NOT NULL,
    branch_id    BIGINT NOT NULL,
    note         TEXT,
    status       VARCHAR(16) NOT NULL,
    created_by   BIGINT,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at TIMESTAMPTZ
);

CREATE TABLE IF NOT EXISTS stocktake_item (
    id           BIGSERIAL PRIMARY KEY,
    stocktake_id BIGINT NOT NULL REFERENCES stocktake(id),
    sku_id       BIGINT NOT NULL,
    counted_qty  INT NOT NULL CHECK (counted_qty >= 0),
    system_qty   INT,
    diff         INT
);

-- ============ 4. ORDER HUB / STOCK LEVELS / REPORTING (BE3) ============
CREATE TABLE IF NOT EXISTS stock_levels (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id     UUID NOT NULL REFERENCES tenants(id),
    branch_id     UUID NOT NULL REFERENCES branches(id),
    sku_id        UUID NOT NULL REFERENCES product_variants(id),
    on_hand       INT NOT NULL DEFAULT 0,
    reserved      INT NOT NULL DEFAULT 0,
    reorder_point INT NOT NULL DEFAULT 0,
    version       BIGINT NOT NULL DEFAULT 0,
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, branch_id, sku_id)
);
CREATE INDEX IF NOT EXISTS ix_stock_tenant_sku ON stock_levels (tenant_id, sku_id);

CREATE TABLE IF NOT EXISTS inventory_transactions (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id      UUID NOT NULL REFERENCES tenants(id),
    branch_id      UUID NOT NULL REFERENCES branches(id),
    sku_id         UUID NOT NULL REFERENCES product_variants(id),
    type           VARCHAR(3)  NOT NULL,
    reason         VARCHAR(20) NOT NULL,
    quantity       INT NOT NULL CHECK (quantity > 0),
    balance_after  INT NOT NULL,
    unit_cost      NUMERIC(18,4),
    reference_type VARCHAR(30),
    reference_id   UUID,
    note           VARCHAR(500),
    created_by     UUID REFERENCES users(id),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS orders (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id           UUID NOT NULL REFERENCES tenants(id),
    branch_id           UUID NOT NULL REFERENCES branches(id),
    code                VARCHAR(50) NOT NULL,
    channel             VARCHAR(10) NOT NULL,
    external_order_id   VARCHAR(100),
    status              VARCHAR(12) NOT NULL DEFAULT 'DRAFT',
    customer_name       VARCHAR(200),
    customer_phone      VARCHAR(30),
    shipping_address    VARCHAR(500),
    payment_method      VARCHAR(10),
    subtotal            NUMERIC(18,2) NOT NULL DEFAULT 0,
    discount            NUMERIC(18,2) NOT NULL DEFAULT 0,
    total               NUMERIC(18,2) NOT NULL DEFAULT 0,
    reserved_expires_at TIMESTAMPTZ,
    created_by          UUID REFERENCES users(id),
    version             BIGINT NOT NULL DEFAULT 0,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, code)
);
CREATE UNIQUE INDEX IF NOT EXISTS ux_orders_external ON orders (tenant_id, channel, external_order_id) WHERE external_order_id IS NOT NULL;
CREATE INDEX IF NOT EXISTS ix_orders_tenant_created ON orders (tenant_id, created_at);
CREATE INDEX IF NOT EXISTS ix_orders_status ON orders (tenant_id, status, reserved_expires_at);

CREATE TABLE IF NOT EXISTS order_items (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id  UUID NOT NULL REFERENCES tenants(id),
    order_id   UUID NOT NULL REFERENCES orders(id),
    sku_id     UUID NOT NULL REFERENCES product_variants(id),
    quantity   INT NOT NULL CHECK (quantity > 0),
    unit_price NUMERIC(18,2) NOT NULL,
    cost_price NUMERIC(18,4)
);
CREATE INDEX IF NOT EXISTS ix_order_items_order ON order_items (tenant_id, order_id);
CREATE INDEX IF NOT EXISTS ix_order_items_sku   ON order_items (tenant_id, sku_id);

CREATE TABLE IF NOT EXISTS order_status_history (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id   UUID NOT NULL REFERENCES tenants(id),
    order_id    UUID NOT NULL REFERENCES orders(id),
    from_status VARCHAR(12),
    to_status   VARCHAR(12) NOT NULL,
    changed_by  UUID REFERENCES users(id),
    changed_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS webhook_events (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id         UUID NOT NULL REFERENCES tenants(id),
    channel           VARCHAR(10) NOT NULL,
    external_event_id VARCHAR(100) NOT NULL,
    payload           JSONB NOT NULL,
    status            VARCHAR(12) NOT NULL DEFAULT 'RECEIVED',
    error             VARCHAR(500),
    received_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, channel, external_event_id)
);

CREATE TABLE IF NOT EXISTS notifications (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id  UUID NOT NULL REFERENCES tenants(id),
    branch_id  UUID REFERENCES branches(id),
    type       VARCHAR(20) NOT NULL,
    message    VARCHAR(500) NOT NULL,
    read       BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS ix_notifications_tenant ON notifications (tenant_id, read, created_at);