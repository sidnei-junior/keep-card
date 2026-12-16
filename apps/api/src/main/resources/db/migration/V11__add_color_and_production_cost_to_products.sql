ALTER TABLE products
    ADD COLUMN color           VARCHAR(16),
    ADD COLUMN production_cost INTEGER;

UPDATE products
SET color = (ARRAY['PINK', 'BLUE', 'BROWN', 'YELLOW', 'PURPLE', 'GREEN', 'AQUA', 'LILAC'])[(ordered.position - 1) % 8 + 1],
    production_cost = 300
FROM (SELECT id, ROW_NUMBER() OVER (ORDER BY created_at, id) AS position FROM products) ordered
WHERE products.id = ordered.id;

ALTER TABLE products
    ALTER COLUMN color SET NOT NULL,
    ALTER COLUMN production_cost SET NOT NULL,
    ADD CONSTRAINT products_color_check
        CHECK (color IN ('PINK', 'BLUE', 'BROWN', 'YELLOW', 'GREEN', 'PURPLE', 'AQUA', 'LILAC')),
    ADD CONSTRAINT products_production_cost_check CHECK (production_cost >= 0);
