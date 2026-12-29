# AgriConnect (working title)

**Direct Farmer–Buyer Marketplace & Farm Management Platform**

Built from the project blueprint: `agriculture_startup_complete_project_blueprint.pdf` (v1.0, 28 Dec 2026).
The name "AgriConnect" is a temporary working title; no final brand has been selected.

> **Honest status:** This is a portfolio / pre-launch project built to the blueprint, running on
> **seeded sample (demo) data**. It is not a live startup, has no real users, and mandi prices shown
> are sample data — not live prices. It is designed so it can evolve into a real hyperlocal pilot
> later (see `PUBLISH_ROADMAP.md`).

## What it does

- **Farmers** register (no land ownership documents), list crops with quantity, optional expected
  price, quality, moisture, availability and photos, discover buyers, and maintain crop-wise
  expense/profit, fertilizer and treatment records.
- **Buyers** post purchase requirements (crop, quantity, quality/moisture, optional target price,
  delivery location/date, sample photos) and discover farmer listings.
- **Matching** is rule-based and explainable (crop, quantity, district, moisture, dates) with a
  score and human-readable reasons. No AI, no public auction/bidding.
- **Mandi prices** show min/max/modal price with mandi, date and source as a reference only.
- **Contact** is direct phone/WhatsApp with a contact-visibility setting. Negotiation is optional
  and private (offer / counter / accept / reject).
- **Deals** are recorded only after both sides confirm, with payment records/status, saved repeat
  connections and private transaction history. The platform records payment status; it does not
  hold or process money.
- **Farm management:** crop seasons, expenses by category, profit calculation that distinguishes
  estimated vs actual revenue and flags incomplete data, fertilizer history, disease/pesticide
  treatment history, and voice/text expense entry that must be confirmed before saving.
- **Transport:** provider directory with vehicles, estimate-labelled cost calculator, and optional
  transport booking linked to a deal.
- **Admin:** user list, verification status, listing moderation, crop catalog, reports.

## Tech stack

| Layer | Technology |
|---|---|
| Frontend | React + Vite, mobile-friendly, Hindi/English toggle, API authentication by default |
| Backend | Java 17, Spring Boot 3, Spring Security (BCrypt + JWT), Spring Data JPA, Bean Validation |
| Database | MySQL (Docker/prod), H2 in-memory (local dev profile), Flyway migrations |
| API testing | `api.http` examples (REST Client / IntelliJ HTTP Client) |
| Ops | Docker + docker-compose, env-based config (`.env.example`), Actuator health endpoint |

## Architecture

```mermaid
flowchart LR
  U[Farmer / Buyer / Transport Provider / Admin] --> FE[React + Vite frontend]
  FE -->|REST + JWT| API[Spring Boot API]
  API --> SEC[Spring Security<br/>BCrypt + JWT filter]
  API --> SVC[Service layer<br/>matching, deals, farm, transport]
  SVC --> JPA[Spring Data JPA]
  JPA --> DB[(MySQL / H2 demo)]
  SVC --> MANDI[MandiPriceProvider adapter]
  MANDI --> SAMPLE[Sample data today]
  MANDI -.-> AGMARK[Agmarknet data.gov.in later]
```

Backend layers: `controller → service → repository → entity`, DTO records for API contracts,
global exception handler, ownership/participant checks in the service layer.

## ER diagram (main entities)

```mermaid
erDiagram
  USER ||--o{ CROP_LISTING : "farmer lists"
  USER ||--o{ BUYER_REQUIREMENT : "buyer posts"
  USER ||--o{ DEAL : "farmer in"
  USER ||--o{ DEAL : "buyer in"
  DEAL ||--o{ DEAL_PAYMENT : has
  USER ||--o{ OFFER : sends
  USER ||--o{ SAVED_CONNECTION : saves
  USER ||--o{ CROP_SEASON : maintains
  CROP_SEASON ||--o{ EXPENSE : has
  CROP_SEASON ||--o{ FERTILIZER_RECORD : has
  CROP_SEASON ||--o{ CROP_TREATMENT : has
  USER ||--o{ VEHICLE : "provider owns"
  DEAL ||--o{ TRANSPORT_BOOKING : "may have"
  CROP_LISTING ||--o{ LISTING_PHOTO : has
  BUYER_REQUIREMENT ||--o{ REQUIREMENT_PHOTO : has
  CROP ||--o{ MANDI_PRICE : "priced in mandis"
```

## How to run

### Frontend with real API authentication (default)

```bash
cd frontend
npm install
npm run dev        # http://localhost:5173
```

The frontend defaults to real API mode. Set `VITE_API_URL` if the backend is not at
`http://localhost:8080`. Authentication tokens are persisted in local storage and sent
as bearer tokens. Marketplace, ranked matching, and private offers use the backend APIs.
Deals, farm records, and transport dashboards are still being connected and do not show
mock records in real API mode.

To explicitly run the old sample UI without the backend, set `VITE_DEMO_MODE=true` in the
frontend environment before starting Vite. The sample-data banner is shown in this mode.

### Backend (local demo, H2 in-memory)

Requires JDK 17+ and Maven.

```bash
cd backend
mvn spring-boot:run     # http://localhost:8080, health: /actuator/health
```

In the local dev profile, seeded demo accounts (password `Demo@123`, sample data only):
`farmer@demo.agriconnect`, `buyer@demo.agriconnect`,
`transport@demo.agriconnect`, `admin@demo.agriconnect`.

To test frontend login, start the dev backend as above, start the frontend with `npm run dev`,
open `http://localhost:5173`, choose Sign in, and use one of those email addresses with
password `Demo@123`. Demo accounts are only seeded in the backend dev profile; the Docker
prod profile does not seed them.

### Backend + MySQL with Docker

```bash
cp .env.example .env    # fill real values, never commit .env
docker compose up --build
```

### Tests

```bash
cd backend && mvn test   # matching, profit and voice-parse unit tests
cd frontend && npm run build
```

## API overview

Full examples in [`api.http`](api.http).

| Area | Endpoints |
|---|---|
| Auth | `POST /api/auth/register`, `POST /api/auth/login`, `GET /api/auth/me`, `POST /api/auth/otp/request`, `POST /api/auth/otp/verify` (OTP stub) |
| Listings | `GET/POST /api/listings`, `GET/PUT/DELETE /api/listings/{id}`, `POST/GET /api/listings/{id}/photos` |
| Requirements | `GET/POST /api/requirements`, `GET/PUT/DELETE /api/requirements/{id}`, `POST /api/requirements/{id}/photos` |
| Matching | `GET /api/matches?listingId=` or `?requirementId=` |
| Mandi prices | `GET /api/mandi-prices?crop=&district=` |
| Contact | `GET /api/users/{id}/contact` (respects contact visibility) |
| Offers | `POST /api/offers` (listing or requirement target), `GET /api/offers/mine` (participants only), `POST /api/offers/{id}/counter|accept|reject` |
| Deals | `POST /api/deals`, `GET /api/deals/mine`, `PATCH /api/deals/{id}/payment-status`, `POST/GET /api/deals/{id}/payments` |
| Connections / history | `POST/GET/DELETE /api/connections...`, `GET /api/history/mine` |
| Farm | `POST/GET /api/farm/crop-seasons...`, `.../expenses`, `.../summary`, `.../fertilizers`, `.../treatments`, `POST /api/farm/voice-expense/parse` |
| Transport | `GET/POST /api/transport/vehicles`, `POST /api/transport/estimate`, `POST/GET /api/transport/bookings...` |
| Admin / catalog / reports | `GET /api/admin/stats|users|reports`, `PATCH /api/admin/...`, `GET /api/crops`, `POST /api/reports` |
| Health | `GET /actuator/health` |

## Mandi price data: sample today, Agmarknet later

`MandiPriceProvider` is an adapter interface. `SampleMandiPriceProvider` reads seeded rows whose
`source` is `"SAMPLE DATA (demo) - not live Agmarknet price"`. To go live, implement
`AgmarknetMandiPriceProvider` calling the data.gov.in AGMARKNET dataset
("Current daily price of various commodities", API key via `DATA_GOV_IN_API_KEY` env var),
map market/district/state/commodity/arrival-date/min/max/modal price into `MandiPrice`, and keep
source + date on every row. Stale or missing data must never be presented as current.

## Blueprint feature-coverage checklist

Mapping of `agriculture_startup_complete_project_blueprint.pdf` sections to this build.
Status labels follow the PDF exactly.

| PDF section | Feature | PDF status | In this build |
|---|---|---|---|
| 2.1 | Farmer registration (name, mobile OTP, village, district, language; no land docs) | Agreed | ✅ Built (OTP is a clearly-marked stub, no SMS yet) |
| 2.2 | Buyer registration (business name/location, crops purchased) | Agreed | ✅ Built |
| 2.3 | Transport provider + vehicles | Agreed | ✅ Built |
| 2.4 | Admin (users, moderation, verification, crop catalog, reports) | Agreed | ✅ Built |
| 3.1 | Farmer crop listings + photos + status | Agreed | ✅ Built (photos as URL records; file upload storage is a publish step) |
| 3.2 | Buyer purchase requirements + sample photos | Agreed | ✅ Built |
| 3.3 | Smart matching with reasons | Agreed | ✅ Built (rule-based) |
| 3.4 | Mandi price comparison with date/source | Agreed | ✅ Built with sample data + Agmarknet adapter boundary |
| 3.5 | Direct phone/WhatsApp contact + visibility | Agreed | ✅ Built |
| 3.6 | Private price negotiation | Optional | ✅ Built (offer/counter/accept/reject, never public) |
| 4.1 | Deal record on confirmation | Core | ✅ Built |
| 4.2 | Repeat buyer connections | Agreed | ✅ Built |
| 4.3 | Private transaction history | Agreed | ✅ Built |
| 4.4 | Payment records/status (no money processing) | Agreed | ✅ Built |
| 5.1–5.2 | Crop-season expenses + profit (estimated vs actual, incomplete flag) | Agreed | ✅ Built |
| 5.3 | Voice expense entry with confirm-before-save | Agreed | ✅ Built (Web Speech API in browser + backend text-parse endpoint) |
| 5.4 | Fertilizer history | Agreed | ✅ Built |
| 5.5 | Disease/pesticide treatment history | Agreed | ✅ Built |
| 6.1 | Transport cost calculator (estimate-labelled) | Agreed | ✅ Built |
| 6.2 | Transport provider directory | Agreed | ✅ Built |
| 6.3 | Transport booking linked to deal | Supporting | ✅ Built (optional) |
| 7 | Digital weighment record | Proposed / pending | ⏳ Future scope, not built as confirmed feature |
| 7 | Delivery status updates | Proposed / pending | ⏳ Future scope |
| 7 | Live GPS tracking | Later possibility | ⏳ Future scope |
| 7 | Receipt-photo expense entry, weather, reminders, nearby services, community, govt schemes | Not decided | ⏳ Future scope |
| 7 | Advanced AI matching | Later possibility | ⏳ Future scope (rule-based now) |
| 1/7 | Land ownership documents | Explicitly excluded | 🚫 Not collected |
| 1/7 | Public multi-buyer auction/bidding | Explicitly excluded | 🚫 Not built |
| 1/7 | Compulsory in-platform negotiation | Explicitly excluded | 🚫 Negotiation stays optional |
| 5 | Detailed daily farming diary | Explicitly excluded | 🚫 Not built |

## Security & privacy notes

- Passwords hashed with BCrypt; JWT secret from `JWT_SECRET` env var (dev default is clearly marked
  and must be changed anywhere real). Stateless sessions, role-based authorization, CORS allowlist
  from env, Bean Validation on inputs, ownership/participant checks on private records.
- Phone verification is shown separately from business verification; nobody is labelled "verified"
  unless an admin sets it after real checks.
- TODO before public launch: OTP rate limiting + real SMS provider, login rate limiting, photo
  upload scanning/storage, audit log persistence. See `PUBLISH_ROADMAP.md`.

## Screenshots

_Add screenshots here after running locally (frontend demo tabs + API responses).
Placeholder only — no screenshots are claimed yet._

## Project structure

```
mvp/
  backend/    Spring Boot API (controller/service/repository/dto/entity/security/config)
  frontend/   React + Vite app (demo mode with sample data)
  api.http    API examples
  docker-compose.yml, .env.example
  README.md, RESUME.md, PUBLISH_ROADMAP.md, BUILD_NOTES.md
```
