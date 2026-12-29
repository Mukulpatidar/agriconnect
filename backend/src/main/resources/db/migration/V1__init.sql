-- Flyway migration (MySQL). Enable with FLYWAY_ENABLED=true and JPA_DDL_AUTO=validate.
-- For local H2 demo, Hibernate creates schema automatically (ddl-auto=update).
CREATE TABLE users (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(255) NOT NULL,
 email VARCHAR(255) NOT NULL UNIQUE, password_hash VARCHAR(255) NOT NULL,
 mobile VARCHAR(20) NOT NULL, role VARCHAR(30) NOT NULL, village VARCHAR(255),
 district VARCHAR(255) NOT NULL, preferred_language VARCHAR(50),
 phone_verified BOOLEAN NOT NULL DEFAULT FALSE, business_name VARCHAR(255),
 business_location VARCHAR(255), crops_purchased VARCHAR(500), service_areas VARCHAR(500),
 verification_status VARCHAR(30), contact_visibility VARCHAR(30), created_at DATETIME NOT NULL);
CREATE TABLE crops (id BIGINT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(120) NOT NULL UNIQUE, category VARCHAR(120));
CREATE TABLE crop_listings (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, farmer_id BIGINT NOT NULL, crop_name VARCHAR(120) NOT NULL,
 quantity_quintals DECIMAL(12,2) NOT NULL, expected_price_per_quintal DECIMAL(12,2),
 quality_notes VARCHAR(500), moisture_percent DECIMAL(5,2), district VARCHAR(120) NOT NULL,
 village VARCHAR(120), available_from DATE, status VARCHAR(30) NOT NULL, created_at DATETIME NOT NULL,
 CONSTRAINT fk_listing_farmer FOREIGN KEY (farmer_id) REFERENCES users(id));
CREATE TABLE buyer_requirements (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, buyer_id BIGINT NOT NULL, crop_name VARCHAR(120) NOT NULL,
 required_quantity_quintals DECIMAL(12,2) NOT NULL, target_price_per_quintal DECIMAL(12,2),
 quality_notes VARCHAR(500), max_moisture_percent DECIMAL(5,2), delivery_district VARCHAR(120) NOT NULL,
 required_by DATE, status VARCHAR(30) NOT NULL, created_at DATETIME NOT NULL,
 CONSTRAINT fk_req_buyer FOREIGN KEY (buyer_id) REFERENCES users(id));
CREATE TABLE mandi_prices (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, crop_name VARCHAR(120) NOT NULL, mandi_name VARCHAR(200) NOT NULL,
 district VARCHAR(120) NOT NULL, state VARCHAR(120) NOT NULL, price_date DATE NOT NULL,
 min_price_per_quintal DECIMAL(12,2), max_price_per_quintal DECIMAL(12,2),
 modal_price_per_quintal DECIMAL(12,2), source VARCHAR(300) NOT NULL);
CREATE TABLE deals (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, farmer_id BIGINT NOT NULL, buyer_id BIGINT NOT NULL,
 crop_name VARCHAR(120) NOT NULL, quantity_quintals DECIMAL(12,2) NOT NULL,
 agreed_price_per_quintal DECIMAL(12,2) NOT NULL, delivery_location VARCHAR(300),
 expected_delivery_date DATE, payment_due_date DATE, status VARCHAR(30) NOT NULL,
 payment_status VARCHAR(30) NOT NULL, created_at DATETIME NOT NULL,
 CONSTRAINT fk_deal_farmer FOREIGN KEY (farmer_id) REFERENCES users(id),
 CONSTRAINT fk_deal_buyer FOREIGN KEY (buyer_id) REFERENCES users(id));
-- Remaining tables (offers, deal_payments, saved_connections, crop_seasons, expenses,
-- fertilizer_records, crop_treatments, vehicles, transport_bookings, reports,
-- listing_photos, requirement_photos) follow the same pattern from the JPA entities;
-- generate the full DDL with Hibernate hbm2ddl or add V2 migration before production use.
