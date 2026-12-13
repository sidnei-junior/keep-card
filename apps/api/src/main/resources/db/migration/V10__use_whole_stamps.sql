UPDATE products
SET stamp_value = CEIL(stamp_value * 2 / 100.0) * 100,
    reward_cost = CEIL(reward_cost * 2 / 100.0) * 100;

ALTER TABLE products
    ADD CONSTRAINT products_stamp_value_whole CHECK (stamp_value % 100 = 0),
    ADD CONSTRAINT products_reward_cost_whole CHECK (reward_cost % 100 = 0);

UPDATE purchase_items SET stamp_value = stamp_value * 2;
UPDATE stamp_entries SET amount = amount * 2;
UPDATE redemptions SET cost = cost * 2;
UPDATE redemption_parts SET amount = amount * 2;

INSERT INTO cards (id, number, customer_id, issued_at)
SELECT gen_random_uuid(), nextval('card_number_seq'), missing.customer_id, now()
FROM (
    SELECT earned.customer_id
    FROM (SELECT customer_id, SUM(amount) AS stamps FROM stamp_entries GROUP BY customer_id) earned
    CROSS JOIN LATERAL generate_series(
        (SELECT COUNT(*) FROM cards WHERE cards.customer_id = earned.customer_id) + 1,
        earned.stamps / 1000 + 1
    )
    WHERE earned.stamps > 0
    ORDER BY earned.customer_id
) missing;
