-- Monitoring counts them several times a minute, and there should be almost none.
CREATE INDEX ix_payment_review ON payment (id) WHERE status = 'NEEDS_REVIEW';
