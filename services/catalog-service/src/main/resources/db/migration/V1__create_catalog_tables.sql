CREATE TABLE category (
    id   uuid         NOT NULL,
    slug varchar(100) NOT NULL,
    name varchar(120) NOT NULL,
    CONSTRAINT pk_category PRIMARY KEY (id),
    CONSTRAINT uk_category_slug UNIQUE (slug)
);

CREATE TABLE product (
    id             uuid           NOT NULL,
    sku            varchar(40)    NOT NULL,
    name           varchar(200)   NOT NULL,
    description    text           NOT NULL,
    price_amount   numeric(19, 4) NOT NULL,
    price_currency varchar(3)     NOT NULL,
    status         varchar(20)    NOT NULL,
    category_id    uuid           NOT NULL,
    version        bigint         NOT NULL,
    created_at     timestamptz    NOT NULL,
    updated_at     timestamptz    NOT NULL,
    CONSTRAINT pk_product PRIMARY KEY (id),
    CONSTRAINT uk_product_sku UNIQUE (sku),
    CONSTRAINT fk_product_category FOREIGN KEY (category_id) REFERENCES category (id),
    CONSTRAINT ck_product_price_positive CHECK (price_amount > 0),
    CONSTRAINT ck_product_status CHECK (status IN ('ACTIVE', 'ARCHIVED'))
);
