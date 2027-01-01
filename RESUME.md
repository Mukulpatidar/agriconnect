# AgriConnect — Resume & Interview Notes

Honest positioning: a full-stack pre-launch / portfolio project built strictly from a written
product blueprint (`blueprint.pdf`), running locally on Docker (MySQL 8 + Spring Boot + React).
Live mandi prices are fetched from Agmarknet (`data.gov.in`) when `DATA_GOV_IN_API_KEY` is set;
mobile SMS OTP requires a production SMS/DLT provider account. Do **not** claim real users,
public production deployment, or revenue.

## Resume bullets (grounded in what works now)

- Built **AgriConnect**, a direct farmer–buyer marketplace & farm-management platform
  (**Java 25, Spring Boot 3.5.16, Spring Security + JWT, Spring Data JPA, MySQL 8, Flyway V1–V9,
  React + Vite**) covering Farmer, Buyer, Transport Provider, and Admin roles.
- Implemented JWT authentication (BCrypt passwords, stateless sessions, 401 logout), IP sliding-window
  rate limiting on login/OTP endpoints, security headers (`nosniff`, `DENY`, CSP, Referrer-Policy),
  role-based routes, ownership/participant checks on private records, and admin audit logging.
- Built real multipart photo uploads for listings/requirements (JPG/PNG/WebP validation including
  magic bytes, 5 MB limit, max 5 photos, owner-only delete, persistent Docker volume behind a
  `FileStorageService` interface).
- Replaced OTP stub with a provider-ready OTP module (BCrypt-hashed DB storage, 5-min expiry,
  3-attempt lock, 60s resend cooldown, 5/hr rate limit, dev-only console provider, prod `503`
  when SMS keys are absent).
- Integrated live **Agmarknet (`data.gov.in`)** daily mandi prices with configurable hyperlocal
  `AGMARKNET_MARKETS` filtering, pagination with hard timeouts/retries, idempotent upsert
  deduplication, stale-date warnings, and labelled `SAMPLE` fallback.
- Built rule-based explainable crop matching, private optional offers/counter-offers, dual-confirmed
  deals with payment status tracking (no gateway/escrow), crop-season expense/profit tracking with
  confirm-before-save voice/text expense parsing, and Hindi-first bilingual mobile UI (`360px+`).
- Covered backend with **46 JUnit/MockMvc integration & unit tests** (auth, authorization, photo
  upload, OTP rules, Agmarknet pagination/failure, audit logs, matching, profit math, voice parse)
  and frontend with Vitest tests + Docker fresh-DB (`V1–V9`) verification.

## Honest status (what is real vs what needs external accounts)

- **Real & working locally:** auth, profile, listings/requirements, real photo upload, matching,
  private offers, dual-confirmed deals + payment records, farm management + voice/text parsing,
  transport directory/calculator/booking, admin panel + audit logs, **live Agmarknet mandi prices**,
  Hindi/English mobile UI, Docker Compose + Flyway `V1–V9`.
- **Needs external account/keys before public launch:** MSG91/Twilio account + India TRAI DLT
  registration (`SMS_PROVIDER`, `SMS_API_KEY`, `SMS_SENDER_ID`, `SMS_TEMPLATE_ID`) for live SMS OTP;
  cloud hosting with HTTPS, backups, and object storage (S3/Cloudinary) for uploaded photos.
