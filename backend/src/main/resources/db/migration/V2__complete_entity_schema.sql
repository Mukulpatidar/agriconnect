-- Complete the JPA entity schema left by V1. V1 remains unchanged.

CREATE TABLE offers (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 from_user_id BIGINT NOT NULL,
 to_user_id BIGINT NOT NULL,
 crop_name VARCHAR(120) NOT NULL,
 quantity_quintals DECIMAL(12,2) NOT NULL,
 price_per_quintal DECIMAL(12,2) NOT NULL,
 message VARCHAR(500),
 parent_offer_id BIGINT,
 status VARCHAR(30) NOT NULL,
 created_at DATETIME NOT NULL,
 CONSTRAINT fk_offer_from_user FOREIGN KEY (from_user_id) REFERENCES users(id),
 CONSTRAINT fk_offer_to_user FOREIGN KEY (to_user_id) REFERENCES users(id),
 CONSTRAINT fk_offer_parent FOREIGN KEY (parent_offer_id) REFERENCES offers(id)
);

CREATE TABLE deal_payments (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 deal_id BIGINT NOT NULL,
 amount DECIMAL(12,2) NOT NULL,
 payment_date DATE,
 method VARCHAR(100),
 note VARCHAR(500),
 CONSTRAINT fk_payment_deal FOREIGN KEY (deal_id) REFERENCES deals(id)
);

CREATE TABLE saved_connections (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 owner_id BIGINT NOT NULL,
 connection_id BIGINT NOT NULL,
 note VARCHAR(500),
 CONSTRAINT fk_connection_owner FOREIGN KEY (owner_id) REFERENCES users(id),
 CONSTRAINT fk_connection_user FOREIGN KEY (connection_id) REFERENCES users(id)
);

CREATE TABLE crop_seasons (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 farmer_id BIGINT NOT NULL,
 crop_name VARCHAR(120) NOT NULL,
 season_label VARCHAR(120) NOT NULL,
 estimated_revenue DECIMAL(12,2),
 actual_revenue DECIMAL(12,2),
 CONSTRAINT fk_season_farmer FOREIGN KEY (farmer_id) REFERENCES users(id)
);

CREATE TABLE expenses (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 crop_season_id BIGINT NOT NULL,
 category VARCHAR(30) NOT NULL,
 amount DECIMAL(12,2) NOT NULL,
 expense_date DATE,
 note VARCHAR(500),
 CONSTRAINT fk_expense_season FOREIGN KEY (crop_season_id) REFERENCES crop_seasons(id)
);

CREATE TABLE fertilizer_records (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 crop_season_id BIGINT NOT NULL,
 fertilizer_name VARCHAR(200) NOT NULL,
 quantity VARCHAR(100),
 cost DECIMAL(12,2),
 application_date DATE,
 observation VARCHAR(500),
 CONSTRAINT fk_fertilizer_season FOREIGN KEY (crop_season_id) REFERENCES crop_seasons(id)
);

CREATE TABLE crop_treatments (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 crop_season_id BIGINT NOT NULL,
 disease_or_pest VARCHAR(200) NOT NULL,
 observed_date DATE,
 treatment_name VARCHAR(200),
 quantity VARCHAR(100),
 cost DECIMAL(12,2),
 application_date DATE,
 observation VARCHAR(500),
 photo_url VARCHAR(1000),
 CONSTRAINT fk_treatment_season FOREIGN KEY (crop_season_id) REFERENCES crop_seasons(id)
);

CREATE TABLE vehicles (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 provider_id BIGINT NOT NULL,
 vehicle_type VARCHAR(120) NOT NULL,
 registration_number VARCHAR(120),
 load_capacity_quintals DECIMAL(12,2),
 service_areas VARCHAR(500),
 indicative_rate_per_km DECIMAL(12,2),
 CONSTRAINT fk_vehicle_provider FOREIGN KEY (provider_id) REFERENCES users(id)
);

CREATE TABLE transport_bookings (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 deal_id BIGINT,
 provider_id BIGINT NOT NULL,
 vehicle_id BIGINT,
 booked_by_id BIGINT NOT NULL,
 pickup_location VARCHAR(300) NOT NULL,
 delivery_location VARCHAR(300) NOT NULL,
 booking_date DATE,
 agreed_cost DECIMAL(12,2),
 status VARCHAR(30) NOT NULL,
 CONSTRAINT fk_booking_deal FOREIGN KEY (deal_id) REFERENCES deals(id),
 CONSTRAINT fk_booking_provider FOREIGN KEY (provider_id) REFERENCES users(id),
 CONSTRAINT fk_booking_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id),
 CONSTRAINT fk_booking_user FOREIGN KEY (booked_by_id) REFERENCES users(id)
);

CREATE TABLE reports (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 reporter_id BIGINT NOT NULL,
 target_type VARCHAR(30) NOT NULL,
 target_id BIGINT,
 reason VARCHAR(500) NOT NULL,
 status VARCHAR(30) NOT NULL,
 CONSTRAINT fk_report_reporter FOREIGN KEY (reporter_id) REFERENCES users(id)
);

CREATE TABLE listing_photos (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 listing_id BIGINT NOT NULL,
 photo_url VARCHAR(1000) NOT NULL,
 CONSTRAINT fk_listing_photo FOREIGN KEY (listing_id) REFERENCES crop_listings(id)
);

CREATE TABLE requirement_photos (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 requirement_id BIGINT NOT NULL,
 photo_url VARCHAR(1000) NOT NULL,
 CONSTRAINT fk_requirement_photo FOREIGN KEY (requirement_id) REFERENCES buyer_requirements(id)
);
