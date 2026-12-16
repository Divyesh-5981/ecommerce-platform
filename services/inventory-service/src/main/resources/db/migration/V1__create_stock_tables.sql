CREATE TABLE stock (
    product_id uuid    NOT NULL,
    on_hand    integer NOT NULL,
    reserved   integer NOT NULL,
    CONSTRAINT pk_stock PRIMARY KEY (product_id),
    CONSTRAINT ck_stock_reserved_not_negative CHECK (reserved >= 0),
    CONSTRAINT ck_stock_never_oversold CHECK (reserved <= on_hand)
);

CREATE TABLE reservation (
    id         uuid        NOT NULL,
    order_id   uuid        NOT NULL,
    product_id uuid        NOT NULL,
    quantity   integer     NOT NULL,
    created_at timestamptz NOT NULL,
    CONSTRAINT pk_reservation PRIMARY KEY (id),
    CONSTRAINT uk_reservation_order_product UNIQUE (order_id, product_id),
    CONSTRAINT fk_reservation_stock FOREIGN KEY (product_id) REFERENCES stock (product_id),
    CONSTRAINT ck_reservation_quantity_positive CHECK (quantity > 0)
);
