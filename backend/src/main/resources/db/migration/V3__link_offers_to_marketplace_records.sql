ALTER TABLE offers ADD COLUMN listing_id BIGINT NULL;
ALTER TABLE offers ADD COLUMN requirement_id BIGINT NULL;

ALTER TABLE offers
    ADD CONSTRAINT fk_offer_listing FOREIGN KEY (listing_id) REFERENCES crop_listings(id);
ALTER TABLE offers
    ADD CONSTRAINT fk_offer_requirement FOREIGN KEY (requirement_id) REFERENCES buyer_requirements(id);

CREATE INDEX idx_offer_listing ON offers(listing_id);
CREATE INDEX idx_offer_requirement ON offers(requirement_id);
