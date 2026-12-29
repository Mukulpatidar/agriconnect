ALTER TABLE deals
    ADD COLUMN quality_notes VARCHAR(500) NULL,
    ADD COLUMN moisture_percent DECIMAL(5,2) NULL,
    ADD COLUMN payment_terms VARCHAR(500) NULL,
    ADD COLUMN farmer_confirmed BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN buyer_confirmed BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN accepted_offer_id BIGINT NULL;

UPDATE deals SET status = 'DRAFT' WHERE status = 'AGREED';

ALTER TABLE deals
    ADD CONSTRAINT fk_deal_accepted_offer FOREIGN KEY (accepted_offer_id) REFERENCES offers(id);

CREATE UNIQUE INDEX uq_deal_accepted_offer ON deals(accepted_offer_id);
