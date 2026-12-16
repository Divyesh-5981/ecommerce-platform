CREATE TABLE payment (
    id                 uuid           NOT NULL,
    order_id           uuid           NOT NULL,
    amount             numeric(19, 4) NOT NULL,
    currency           varchar(3)     NOT NULL,
    payment_method     varchar(100)   NOT NULL,
    status             varchar(20)    NOT NULL,
    provider_reference varchar(255),
    attempts           integer        NOT NULL,
    first_attempt_at   timestamptz,
    next_attempt_at    timestamptz    NOT NULL,
    created_at         timestamptz    NOT NULL,
    updated_at         timestamptz    NOT NULL,
    CONSTRAINT pk_payment PRIMARY KEY (id),
    CONSTRAINT uk_payment_order UNIQUE (order_id),
    CONSTRAINT ck_payment_status
        CHECK (status IN ('PENDING', 'SUCCEEDED', 'REFUSED', 'NEEDS_REVIEW')),
    CONSTRAINT ck_payment_amount_positive CHECK (amount > 0),
    CONSTRAINT ck_payment_paid_with_reference
        CHECK ((status = 'SUCCEEDED') = (provider_reference IS NOT NULL))
);

-- The job looks for waiting payments several times a second. Finished ones would only be in its way.
CREATE INDEX ix_payment_due ON payment (next_attempt_at) WHERE status = 'PENDING';
