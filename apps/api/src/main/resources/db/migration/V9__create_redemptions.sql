CREATE TABLE redemptions (
    id           UUID         PRIMARY KEY,
    customer_id  UUID         NOT NULL REFERENCES customers (id),
    product_id   UUID         NOT NULL,
    product_name VARCHAR(120) NOT NULL,
    cost         INT          NOT NULL CHECK (cost > 0),
    status       VARCHAR(16)  NOT NULL CHECK (status IN ('ACTIVE', 'CANCELLED')),
    created_at   TIMESTAMPTZ  NOT NULL,
    updated_at   TIMESTAMPTZ  NOT NULL
);

CREATE INDEX redemptions_customer_id_idx ON redemptions (customer_id);
CREATE INDEX redemptions_recent_idx ON redemptions (created_at DESC);

CREATE TABLE redemption_parts (
    redemption_id UUID NOT NULL REFERENCES redemptions (id),
    line          INT  NOT NULL CHECK (line >= 0),
    customer_id   UUID NOT NULL REFERENCES customers (id),
    amount        INT  NOT NULL CHECK (amount > 0),
    PRIMARY KEY (redemption_id, line),
    UNIQUE (redemption_id, customer_id)
);

CREATE INDEX redemption_parts_customer_id_idx ON redemption_parts (customer_id);
