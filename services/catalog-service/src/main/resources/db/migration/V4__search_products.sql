-- English word forms count as the same word, so "lamps" finds "lamp". A hit in the name is worth
-- more than one in the description.
CREATE FUNCTION product_text(name varchar, description text) RETURNS tsvector
    LANGUAGE sql IMMUTABLE PARALLEL SAFE
    RETURN setweight(to_tsvector('english', name), 'A')
        || setweight(to_tsvector('english', description), 'B');

CREATE INDEX ix_product_active_by_text ON product USING gin (product_text(name, description))
    WHERE status = 'ACTIVE';
CREATE INDEX ix_product_active_by_price ON product (price_amount, id) WHERE status = 'ACTIVE';
