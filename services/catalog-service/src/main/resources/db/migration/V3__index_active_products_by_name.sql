-- Shoppers only ever list active products, so archived rows stay out of both indexes.
CREATE INDEX ix_product_active_by_name ON product (name, id) WHERE status = 'ACTIVE';
CREATE INDEX ix_product_active_by_category ON product (category_id, name, id) WHERE status = 'ACTIVE';
