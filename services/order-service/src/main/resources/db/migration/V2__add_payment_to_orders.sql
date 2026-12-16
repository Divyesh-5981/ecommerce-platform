-- Orders from before payments existed get a value that no provider accepts.
ALTER TABLE orders
    ADD COLUMN contact_email  varchar(254) NOT NULL DEFAULT 'unknown@example.invalid',
    ADD COLUMN payment_method varchar(100) NOT NULL DEFAULT 'pm_unknown';

ALTER TABLE orders
    ALTER COLUMN contact_email DROP DEFAULT,
    ALTER COLUMN payment_method DROP DEFAULT;

ALTER TABLE orders
    DROP CONSTRAINT ck_orders_status,
    DROP CONSTRAINT ck_orders_cancelled_with_reason,
    ADD CONSTRAINT ck_orders_status
        CHECK (status IN ('PENDING', 'STOCK_RESERVED', 'CONFIRMED', 'CANCELLING', 'CANCELLED')),
    ADD CONSTRAINT ck_orders_cancelled_with_reason
        CHECK ((status IN ('CANCELLING', 'CANCELLED')) = (cancel_reason IS NOT NULL));
