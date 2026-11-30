CREATE TABLE products (
    id          UUID         PRIMARY KEY,
    name        VARCHAR(120) NOT NULL,
    price       INTEGER      NOT NULL CHECK (price >= 0),
    stamp_value INTEGER      NOT NULL CHECK (stamp_value >= 0),
    reward_cost INTEGER      CHECK (reward_cost > 0),
    active      BOOLEAN      NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL,
    updated_at  TIMESTAMPTZ  NOT NULL
);

CREATE UNIQUE INDEX products_name_key ON products (lower(name));
