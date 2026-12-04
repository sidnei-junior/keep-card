CREATE TABLE purchases (
    id           UUID        PRIMARY KEY,
    customer_id  UUID        NOT NULL REFERENCES customers (id),
    purchased_on DATE        NOT NULL,
    status       VARCHAR(16) NOT NULL CHECK (status IN ('ACTIVE', 'CANCELLED')),
    created_at   TIMESTAMPTZ NOT NULL,
    updated_at   TIMESTAMPTZ NOT NULL
);

CREATE INDEX purchases_customer_id_idx ON purchases (customer_id);
CREATE INDEX purchases_recent_idx ON purchases (purchased_on DESC, created_at DESC);

CREATE TABLE purchase_items (
    purchase_id  UUID         NOT NULL REFERENCES purchases (id),
    line         INT          NOT NULL CHECK (line >= 0),
    product_id   UUID         NOT NULL,
    product_name VARCHAR(120) NOT NULL,
    unit_price   INT          NOT NULL CHECK (unit_price >= 0),
    stamp_value  INT          NOT NULL CHECK (stamp_value >= 0),
    quantity     INT          NOT NULL CHECK (quantity BETWEEN 1 AND 999),
    PRIMARY KEY (purchase_id, line)
);

CREATE TABLE stamp_entries (
    id          UUID        PRIMARY KEY,
    customer_id UUID        NOT NULL REFERENCES customers (id),
    purchase_id UUID        NOT NULL REFERENCES purchases (id),
    kind        VARCHAR(16) NOT NULL CHECK (kind IN ('CREDIT', 'REVERSAL')),
    amount      INT         NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL,
    CHECK ((kind = 'CREDIT' AND amount >= 0) OR (kind = 'REVERSAL' AND amount <= 0))
);

CREATE INDEX stamp_entries_customer_id_idx ON stamp_entries (customer_id);
