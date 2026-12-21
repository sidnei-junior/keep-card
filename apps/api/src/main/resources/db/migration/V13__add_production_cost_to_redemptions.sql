ALTER TABLE redemptions ADD COLUMN production_cost INT;

UPDATE redemptions
SET production_cost = COALESCE(
    (SELECT products.production_cost FROM products WHERE products.id = redemptions.product_id), 0);

ALTER TABLE redemptions
    ALTER COLUMN production_cost SET NOT NULL,
    ADD CONSTRAINT redemptions_production_cost_check CHECK (production_cost >= 0);
