-- Empty for orders from before. An address is either complete or not there at all.
ALTER TABLE orders
    ADD COLUMN delivery_recipient   varchar(100),
    ADD COLUMN delivery_line1       varchar(200),
    ADD COLUMN delivery_line2       varchar(200),
    ADD COLUMN delivery_city        varchar(100),
    ADD COLUMN delivery_region      varchar(100),
    ADD COLUMN delivery_postal_code varchar(20),
    ADD COLUMN delivery_country     varchar(2),
    ADD CONSTRAINT ck_orders_delivery_complete
        CHECK (num_nulls(delivery_recipient, delivery_line1, delivery_city, delivery_country)
            IN (0, 4));
