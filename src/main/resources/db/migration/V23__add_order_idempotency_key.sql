-- A checkout retried with the same Idempotency-Key returns the order already created.
-- The unique index also stops two simultaneous requests carrying the same key.
ALTER TABLE orders ADD COLUMN idempotency_key VARCHAR(100);

CREATE UNIQUE INDEX uk_orders_user_idempotency_key ON orders (user_id, idempotency_key);
