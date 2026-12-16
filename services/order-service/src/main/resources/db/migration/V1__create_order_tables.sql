CREATE TABLE orders (
    id              uuid           NOT NULL,
    customer_id     varchar(255)   NOT NULL,
    idempotency_key varchar(100)   NOT NULL,
    status          varchar(20)    NOT NULL,
    cancel_reason   varchar(40),
    total_amount    numeric(19, 4) NOT NULL,
    total_currency  varchar(3)     NOT NULL,
    version         bigint         NOT NULL,
    created_at      timestamptz    NOT NULL,
    updated_at      timestamptz    NOT NULL,
    CONSTRAINT pk_orders PRIMARY KEY (id),
    CONSTRAINT uk_orders_customer_key UNIQUE (customer_id, idempotency_key),
    CONSTRAINT ck_orders_status CHECK (status IN ('PENDING', 'STOCK_RESERVED', 'CANCELLED')),
    CONSTRAINT ck_orders_cancelled_with_reason
        CHECK ((status = 'CANCELLED') = (cancel_reason IS NOT NULL))
);

CREATE INDEX ix_orders_customer_newest ON orders (customer_id, created_at, id);

CREATE TABLE order_item (
    order_id       uuid           NOT NULL,
    product_id     uuid           NOT NULL,
    product_name   varchar(200)   NOT NULL,
    quantity       integer        NOT NULL,
    price_amount   numeric(19, 4) NOT NULL,
    price_currency varchar(3)     NOT NULL,
    CONSTRAINT pk_order_item PRIMARY KEY (order_id, product_id),
    CONSTRAINT fk_order_item_order FOREIGN KEY (order_id) REFERENCES orders (id),
    CONSTRAINT ck_order_item_quantity_positive CHECK (quantity > 0)
);
