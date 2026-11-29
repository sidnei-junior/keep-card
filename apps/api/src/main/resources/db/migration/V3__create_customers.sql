CREATE TABLE customers (
    id         UUID         PRIMARY KEY,
    name       VARCHAR(120) NOT NULL,
    account_id UUID,
    linked_at  TIMESTAMPTZ,
    created_at TIMESTAMPTZ  NOT NULL,
    CHECK ((account_id IS NULL) = (linked_at IS NULL))
);

CREATE INDEX customers_account_id_idx ON customers (account_id);
