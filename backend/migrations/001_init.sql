CREATE TABLE listings (
    id            BIGSERIAL PRIMARY KEY,
    source        TEXT          NOT NULL,
    url           TEXT          NOT NULL,
    brand         TEXT          NOT NULL,
    model         TEXT          NOT NULL,
    vram_gb       INT           NOT NULL,   
    price         NUMERIC(10,2) NOT NULL,          
    currency      TEXT          NOT NULL DEFAULT 'USD',
    in_stock      BOOLEAN       NOT NULL,
    scraped_at    TIMESTAMPTZ   NOT NULL,               
    first_seen_at TIMESTAMPTZ   NOT NULL DEFAULT now(), 
    last_seen_at  TIMESTAMPTZ   NOT NULL DEFAULT now(),
    UNIQUE (source, url)                                -- what makes upsert work
);

-- Indexes for the dashboard's GROUP BY queries
CREATE INDEX idx_listings_model      ON listings (model);
CREATE INDEX idx_listings_brand      ON listings (brand);
CREATE INDEX idx_listings_in_stock   ON listings (in_stock) WHERE in_stock = true;
CREATE INDEX idx_listings_price      ON listings (price);