CREATE TABLE production_entries (
    produced_on DATE        NOT NULL,
    product_id  UUID        NOT NULL,
    quantity    INT         NOT NULL CHECK (quantity BETWEEN 1 AND 9999),
    unit_cost   INT         NOT NULL CHECK (unit_cost >= 0),
    recorded_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (produced_on, product_id)
);
