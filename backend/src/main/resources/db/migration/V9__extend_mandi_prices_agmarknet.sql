-- Extend mandi_prices for live Agmarknet/data.gov.in ingestion and upsert deduplication
ALTER TABLE mandi_prices
  ADD COLUMN commodity_name VARCHAR(200) NULL,
  ADD COLUMN variety VARCHAR(200) NOT NULL DEFAULT '',
  ADD COLUMN grade VARCHAR(120) NULL,
  ADD COLUMN is_sample BOOLEAN NOT NULL DEFAULT FALSE,
  ADD COLUMN fetched_at DATETIME NULL;

UPDATE mandi_prices
  SET is_sample = TRUE
  WHERE UPPER(source) LIKE 'SAMPLE%';

CREATE UNIQUE INDEX uq_mandi_price_key
  ON mandi_prices (mandi_name, crop_name, variety, price_date);

CREATE INDEX idx_mandi_price_lookup
  ON mandi_prices (is_sample, price_date, state, district, crop_name);
