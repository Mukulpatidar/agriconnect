ALTER TABLE users
    ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN base_location VARCHAR(255),
    ADD COLUMN transport_available BOOLEAN NOT NULL DEFAULT TRUE;

ALTER TABLE vehicles
    ADD COLUMN indicative_rate_per_quintal_km DECIMAL(12,2),
    ADD COLUMN available BOOLEAN NOT NULL DEFAULT TRUE;

ALTER TABLE transport_bookings
    ADD COLUMN quantity_quintals DECIMAL(12,2);

ALTER TABLE crop_listings
    ADD COLUMN moderation_reason VARCHAR(500);

ALTER TABLE buyer_requirements
    ADD COLUMN moderation_reason VARCHAR(500);

CREATE TABLE admin_audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    actor_id BIGINT NOT NULL,
    action VARCHAR(80) NOT NULL,
    target_type VARCHAR(80) NOT NULL,
    target_id BIGINT,
    reason VARCHAR(500),
    created_at DATETIME NOT NULL,
    CONSTRAINT fk_admin_audit_actor FOREIGN KEY (actor_id) REFERENCES users(id)
);
