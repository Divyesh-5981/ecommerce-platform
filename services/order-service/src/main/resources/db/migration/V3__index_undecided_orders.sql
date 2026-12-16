-- Monitoring asks several times a minute for the oldest one. Finished orders would be in its way.
CREATE INDEX ix_orders_undecided ON orders (created_at)
    WHERE status NOT IN ('CONFIRMED', 'CANCELLED');
