-- Provider-ready OTP verification storage (hashed OTP only, never plaintext)
CREATE TABLE otp_verifications (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  mobile VARCHAR(20) NOT NULL,
  otp_hash VARCHAR(255) NOT NULL,
  expires_at DATETIME NOT NULL,
  attempts INT NOT NULL DEFAULT 0,
  locked BOOLEAN NOT NULL DEFAULT FALSE,
  verified BOOLEAN NOT NULL DEFAULT FALSE,
  consumed BOOLEAN NOT NULL DEFAULT FALSE,
  created_at DATETIME NOT NULL,
  verified_at DATETIME NULL,
  INDEX idx_otp_mobile_created (mobile, created_at)
);
