# AgriConnect — Resume & Interview Notes

Honest positioning: a substantial portfolio project built from a written product blueprint,
running on sample/demo data. Do **not** claim real users, live mandi prices, deployment,
or revenue. Interviewers respect honesty + depth of understanding.

## Resume bullets (pick 3–4)

- Built **AgriConnect**, a direct farmer–buyer marketplace & farm-management platform
  (Java 25, Spring Boot 3, Spring Security, Spring Data JPA, MySQL, React) from a detailed
  product blueprint covering farmer/buyer/transport-provider/admin roles.
- Implemented JWT authentication with BCrypt password hashing and role-based authorization,
  plus ownership/participant checks so deal, payment and farm records stay private.
- Designed rule-based, explainable crop matching (crop, quantity, district, moisture, dates)
  returning a score with human-readable reasons; covered matching, profit-calculation and
  voice-expense parsing logic with JUnit unit tests.
- Built crop-season expense/profit tracking that distinguishes estimated vs actual revenue
  and flags incomplete data, with fertilizer/treatment history and confirm-before-save
  voice/text expense entry (Web Speech API + backend parser).
- Structured mandi prices behind an adapter interface (sample data now, Agmarknet/data.gov.in
  API-ready), with Docker/docker-compose, env-based config and Flyway migration-ready schema.

## LinkedIn / GitHub project description

AgriConnect (working title) — Direct Farmer–Buyer Marketplace & Farm Management Platform.
Farmers list crops, buyers post requirements, and a rule-based matching engine connects them
with explainable scores. Includes mandi price reference, private optional negotiation,
deal + payment records, crop-wise expense/profit tracking with voice expense entry, and a
transport provider directory with cost estimation. Backend: Java 25, Spring Boot 3, Spring
Security (JWT + BCrypt), Spring Data JPA, MySQL/H2. Frontend: React + Vite with Hindi/English
toggle and demo mode. Currently a portfolio project running on sample data, designed to evolve
into a hyperlocal pilot.

## 10 likely interview questions — answer pointers

1. **Why rule-based matching instead of AI/ML?**
   Cold-start data is zero, farmers/buyers need explainable reasons ("same district, quantity
   covers requirement"), and rules are testable. AI later only with real deal data.
2. **How does authentication/authorization work?**
   Register → BCrypt hash stored, never plain text. Login → JWT (subject=email, role claim,
   expiry). `JwtAuthFilter` validates each request, sets `ROLE_*` authority; stateless sessions.
   Service layer additionally checks ownership/participation (e.g. only deal participants can
   see a deal) — role alone is not enough.
3. **Why DTO records instead of exposing entities?**
   Prevents leaking `passwordHash`, avoids lazy-loading/serialization loops, and decouples API
   contract from DB schema. Validation annotations live on request DTOs.
4. **How do you handle mandi price data honestly?**
   Adapter interface `MandiPriceProvider`; sample provider now, Agmarknet/data.gov.in later.
   Every row carries source + date; stale data is never labelled current; prices are reference,
   not a guarantee.
5. **Estimated vs actual profit — why the distinction?**
   Farmers enter expenses over a season; showing "profit" from partial data misleads.
   `ProfitCalculator` uses actual revenue if present, else estimated, and sets
   `complete=false` until actual revenue + expenses exist. Unit-tested.
6. **Voice expense entry: how do you avoid wrong amounts?**
   Parse → show parsed crop/category/amount → farmer confirms or corrects → only then save
   (PDF rule). Parser is keyword/regex based for Hindi-English mix ("khaad", "beej", "majdoor").
7. **Why no public bidding/auction?**
   Product decision from blueprint: private, optional negotiation (offer/counter/accept/reject)
   matches how farmers actually deal on phone/WhatsApp and avoids price-war dynamics.
8. **How would this scale / what breaks first?**
   Listing search needs DB indexes + pagination (already paged); photos move to object storage;
   matching can pre-filter by crop+district in SQL before scoring; OTP/login need rate limiting;
   stateless JWT scales horizontally. Avoid premature microservices — modular monolith first.
9. **MySQL vs H2, and Flyway?**
   H2 in-memory for zero-setup demo; MySQL via docker-compose for realistic runs; Flyway
   migration file provided, enabled via env in production with `ddl-auto=validate`.
10. **What is NOT built and why?**
    Weighment, delivery tracking/GPS, weather, community were "pending/later" in the blueprint,
    so they are documented future scope. Payment processing/escrow deliberately excluded —
    needs legal/financial review before touching money.

## What you must learn / be able to explain yourself

- Walk through one request end-to-end: `POST /api/listings` → controller validation → service
  role check → JPA save → DTO response. Be able to draw the layers.
- JWT structure (header/payload/signature), why BCrypt, why stateless.
- JPA relationships used: `@ManyToOne` (listing→farmer, expense→crop season), enums as strings.
- The matching score weights and one worked example.
- Run it live: frontend demo, backend login with demo account, one API call from `api.http`.
- Honest roadmap: pilot validation before public launch (see PUBLISH_ROADMAP.md).
