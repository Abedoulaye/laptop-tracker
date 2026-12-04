CREATE TABLE thinkpads (
    id BIGSERIAL primary key,
    item_id TEXT,
    title TEXT,
    price_value NUMERIC,
    condition text,
    collected_at timestamp default current_timestamp
);

CREATE TABLE dell_latitudes (
    id BIGSERIAL primary key,
    item_id TEXT,
    title TEXT,
    price_value NUMERIC,
    condition text,
    collected_at timestamp default current_timestamp
);

CREATE TABLE hp_elitebooks (
    id BIGSERIAL primary key,
    item_id TEXT,
    title TEXT,
    price_value NUMERIC,
    condition text,
    collected_at timestamp default current_timestamp
);
/* psql -U postgres -h localhost -d laptops -f migrations.sql */