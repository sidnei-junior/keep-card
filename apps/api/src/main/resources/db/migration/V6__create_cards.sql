CREATE SEQUENCE card_number_seq START WITH 1 INCREMENT BY 1;

CREATE TABLE cards (
    id          UUID        PRIMARY KEY,
    number      BIGINT      NOT NULL UNIQUE CHECK (number > 0),
    customer_id UUID        NOT NULL REFERENCES customers (id),
    issued_at   TIMESTAMPTZ NOT NULL
);

CREATE INDEX cards_customer_id_idx ON cards (customer_id);
