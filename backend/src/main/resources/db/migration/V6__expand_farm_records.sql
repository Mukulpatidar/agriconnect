ALTER TABLE crop_seasons
    ADD COLUMN season_year INT NULL,
    ADD COLUMN sowing_date DATE NULL,
    ADD COLUMN land_size DECIMAL(12,2) NULL,
    ADD COLUMN land_unit VARCHAR(20) NULL;

CREATE TABLE harvest_sales (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    crop_season_id BIGINT NOT NULL,
    quantity_sold_quintals DECIMAL(12,2) NOT NULL,
    price_per_quintal DECIMAL(12,2) NOT NULL,
    sale_date DATE NOT NULL,
    buyer_note VARCHAR(500),
    CONSTRAINT fk_harvest_sale_season FOREIGN KEY (crop_season_id) REFERENCES crop_seasons(id)
);
