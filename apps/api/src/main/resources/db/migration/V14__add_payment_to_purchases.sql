ALTER TABLE purchases
    ADD COLUMN payment_status VARCHAR(16),
    ADD COLUMN paid_at        TIMESTAMPTZ;

UPDATE purchases
SET payment_status = 'PAID',
    paid_at        = purchased_on::timestamp AT TIME ZONE 'America/Sao_Paulo';

ALTER TABLE purchases
    ALTER COLUMN payment_status SET NOT NULL,
    ADD CONSTRAINT purchases_payment_status_check CHECK (payment_status IN ('UNCHECKED', 'PAID')),
    ADD CONSTRAINT purchases_paid_at_check CHECK ((payment_status = 'PAID') = (paid_at IS NOT NULL));

CREATE INDEX purchases_unpaid_idx ON purchases (purchased_on DESC, created_at DESC)
    WHERE payment_status = 'UNCHECKED' AND status = 'ACTIVE';
