# AgriConnect (working title)

**Direct Farmer–Buyer Marketplace & Farm Management Platform**

Built from the project blueprint: `agriculture_startup_complete_project_blueprint.pdf` (v1.0, 28 Dec 2026).
The name "AgriConnect" is a temporary working title; no final brand has been selected.

> **Honest status:** This is a pre-launch / portfolio project built strictly to `blueprint.pdf`.
> Core marketplace, photo upload, matching, private offers, dual-confirmed deals, farm management,
> transport, admin audit logs, and **live Agmarknet (`data.gov.in`) mandi prices** (when
> `DATA_GOV_IN_API_KEY` is configured) work end-to-end. Mobile OTP is provider-ready (dev console
> only; live SMS requires an MSG91/Twilio + India DLT account). It is not publicly deployed and has
> no real-user traction claims.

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
- **Deals** become `AGREED` only after both sides confirm a draft, with validated status transitions,
  payment records/status, saved repeat connections and private transaction history. The platform
  records payment status; it does not hold or process money.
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
| Backend | Java 25, Spring Boot 3, Spring Security (BCrypt + JWT), Spring Data JPA, Bean Validation |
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
as bearer tokens. Marketplace, ranked matching, private offers, deals, and transaction history
use the backend APIs.
Farm records use the backend in real API mode: seasons, expenses, sales/profit summaries,
fertilizer and treatment history, and voice/text expense parsing are farmer-private.
Navigation is role-specific: farmers see Marketplace, Matches, Offers, Deals, Farm Records,
Transport, and Profile; buyers see the same except Farm Records; transport providers see
Transport, Deals, and Profile; admins see only Admin and Profile. The header includes the signed-in
name and role, a Profile shortcut, and Sign out. Transaction History is available from Deals.
Profile changes are self-only at `GET/PUT /api/users/me`; role and email are read-only.
Password changes verify the current BCrypt password at `PUT /api/users/me/password`.

To explicitly run the old sample UI without the backend, set `VITE_DEMO_MODE=true` in the
frontend environment before starting Vite. The sample-data banner is shown in this mode.

### Backend (local demo, H2 in-memory)

Requires JDK 25+ and Maven.

```bash
cd backend
mvn spring-boot:run     # http://localhost:8080, health: /actuator/health
```

Seeded demo accounts (password `Demo@123`, sample data only) are available only with the
local `dev` profile and its in-memory H2 database. Run `mvn spring-boot:run` from `backend/`
to start that setup:
`farmer@demo.agriconnect`, `buyer@demo.agriconnect`,
`transport@demo.agriconnect`, `admin@demo.agriconnect`.

For local frontend login testing, start the dev backend as above, start the frontend with
`npm run dev`, open `http://localhost:5173`, and sign in with one of those accounts.

Docker Compose runs the backend with the `prod` profile and MySQL. It intentionally does not
seed demo accounts or sample users. Register fresh farmer and buyer accounts from the frontend
at `http://localhost:5173`; do not use the dev/H2 demo credentials against Docker prod.

### Backend + MySQL with Docker

On first setup, create the ignored local environment file and replace the example credentials
with strong local-only values:

```bash
cp .env.example .env
docker compose up --build
```

In PowerShell, use `Copy-Item .env.example .env` instead of `cp`. The Compose configuration
requires `DB_USERNAME`, `DB_PASSWORD`, `MYSQL_ROOT_PASSWORD`, `DB_URL`, and `JWT_SECRET` from
`.env`; it will not silently fall back to weak database credentials. `.env` is gitignored and
must never be committed. Uploaded listing/requirement photos are stored in the directory set by
`UPLOAD_DIR` (default `./uploads` locally, `/app/uploads` backed by the named `uploads-data` Docker
volume in Compose) and served at `/uploads/**`. Only JPG, PNG, and WebP files up to 5 MB (max 5
photos per listing/requirement) are accepted.

MySQL initializes its user passwords only when the data volume is empty. Changing `DB_PASSWORD`
in `.env` later does not change the password stored in an existing volume; update the MySQL user
and coordinate the backend setting, or reset the volume only if its data is disposable. A
development/test reset removes the database volume and all its data:

```bash
docker compose down -v
docker compose up --build
```

### Tests

```bash
cd backend && mvn test   # unit and backend integration tests, including deal lifecycle/privacy
cd frontend && npm run build
```

Profile integration coverage includes self-only updates, immutable role/email, buyer and transport
provider fields, password verification, and farmer-only farm APIs.

Farm records are available from the farmer navigation or the dashboard's **Farm Records** action.
Create a crop season first, then add expenses, sales, fertilizer applications, or disease/pest
treatments to that season. The profit summary separates estimated and recorded sale revenue and
marks results incomplete until actual sales and expenses are recorded. Voice expense parsing only
prefills a review form; the farmer must edit or confirm it before an expense is saved. Browsers
without SpeechRecognition can use the typed transcript field.

### Deal lifecycle check

Sign in as a farmer or buyer, then open **Deals**. Create a manual draft with the other party's
user ID, or create one from an accepted private offer. Each party confirms the draft separately;
it stays `DRAFT` until both have confirmed, then one participant can move it to `IN_PROGRESS`.
Record a partial amount and then the remaining amount from the deal detail; payment status is
computed from recorded amounts. This is record-keeping only—no payment is initiated or held.
The **Transaction History** tab is scoped to the signed-in user. Saved connections can be managed
in Deals, and their prior deals are private to the connection owner.

## API overview

Full examples in [`api.http`](api.http).

| Area | Endpoints |
|---|---|
| Auth | `POST /api/auth/register`, `POST /api/auth/login`, `GET /api/auth/me`, `POST /api/auth/otp/request`, `POST /api/auth/otp/verify` (provider-ready OTP; dev logs to console only, prod needs SMS keys) |
| Profile | `GET/PUT /api/users/me`, `PUT /api/users/me/password` (current-password verification; role/email cannot be changed) |
| Listings | `GET/POST /api/listings`, `GET/PUT/DELETE /api/listings/{id}`, `GET/POST /api/listings/{id}/photos`, `POST /api/listings/{id}/photos/upload`, `DELETE /api/listings/{id}/photos/{photoId}` |
| Requirements | `GET/POST /api/requirements`, `GET/PUT/DELETE /api/requirements/{id}`, `GET/POST /api/requirements/{id}/photos`, `POST /api/requirements/{id}/photos/upload`, `DELETE /api/requirements/{id}/photos/{photoId}` |
| Matching | `GET /api/matches?listingId=` or `?requirementId=` |
| Mandi prices | `GET /api/mandi-prices?crop=&state=&district=&mandi=`, `POST /api/admin/mandi-prices/refresh` (admin only) |
| Contact | `GET /api/users/{id}/contact` (respects contact visibility) |
| Offers | `POST /api/offers` (listing or requirement target), `GET /api/offers/mine` (participants only), `POST /api/offers/{id}/counter|accept|reject` |
| Deals | `POST /api/deals`, `POST /api/deals/from-offer/{offerId}`, `GET /api/deals/mine`, `GET /api/deals/{id}`, `POST /api/deals/{id}/confirm`, `PATCH /api/deals/{id}/status`, `POST/GET /api/deals/{id}/payments` |
| Connections / history | `POST/GET/DELETE /api/connections...`, `GET /api/connections/{id}/deals`, `GET /api/history/mine` |
| Farm (farmer only) | `POST/GET /api/farm/crop-seasons...`, `GET /api/farm/summary`, `POST/GET/PUT/DELETE .../expenses`, `POST/GET .../sales`, `GET .../summary`, `POST/GET .../fertilizers`, `POST/GET .../treatments`, `POST /api/farm/voice-expense/parse` |
| Transport | `GET/POST /api/transport/vehicles`, `POST /api/transport/estimate`, `POST/GET /api/transport/bookings...` |
| Admin / catalog / reports | `GET /api/admin/stats|users|reports|audit-logs`, `POST /api/admin/mandi-prices/refresh`, `PATCH /api/admin/...`, `GET /api/crops`, `POST /api/reports` |
| Health | `GET /actuator/health` |

## Mobile OTP configuration (dev vs production SMS)

- **Development (`dev` profile):** `DevOtpProvider` is active **only** in the `dev` profile. It logs the generated 6-digit OTP to the **backend console** (`[DEV ONLY] OTP for mobile ending XXXX: ...`). The OTP is stored BCrypt-hashed in `otp_verifications` and is **never** returned in any API response.
- **Rules enforced on backend:** 6-digit OTP, 5-minute expiry, max 3 wrong verify attempts (locks the OTP), 60-second resend cooldown, max 5 OTP requests per mobile per hour.
- **Production (`prod` profile, including Docker Compose):** `SmsOtpProvider` is active instead of `DevOtpProvider`. If SMS credentials are missing, `POST /api/auth/otp/request` returns HTTP `503` (`"OTP service not configured"`) and never fakes sending an SMS.
- **To enable real SMS later in production:**
  1. Create an **MSG91** or **Twilio** account.
  2. For Indian mobile numbers, complete **TRAI DLT registration** (entity, approved Sender ID, and OTP SMS template).
  3. Set these environment variables (never commit them):
     - `SMS_PROVIDER` (`MSG91` or `TWILIO`)
     - `SMS_API_KEY` (provider API key / auth token)
     - `SMS_SENDER_ID` (DLT-approved Sender ID or Twilio phone number)
     - `SMS_TEMPLATE_ID` (DLT OTP template ID; required for MSG91)
  4. Wire the live HTTP dispatch call inside `SmsOtpProvider.sendOtp(...)` and verify on a test number.

## Mandi price data: live Agmarknet (data.gov.in) + sample fallback

`AgmarknetMandiPriceProvider` (primary implementation of `MandiPriceProvider`) fetches **daily**
mandi prices from the data.gov.in Agmarknet dataset (`resource/9ef84268-d588-465a-a308-a864a43d0070`,
**"Current daily price of various commodities"**). Prices are **daily updates — not real-time**.

- **How to get a free API key:**
  1. Sign up at https://data.gov.in/ and open your profile / API key section.
  2. Request/generate your free API key for the Open Government Data API.
  3. Add `DATA_GOV_IN_API_KEY=<your-key>` to your local `.env` (never commit `.env`).
  4. Optionally set `AGMARKNET_DEFAULT_STATE` (e.g. `Madhya Pradesh`), `AGMARKNET_PAGE_SIZE`, `AGMARKNET_MAX_PAGES`, and `AGMARKNET_MARKETS` (comma-separated district/market names; defaults to 39 nearby/key MP–Rajasthan–Maharashtra–Gujarat–Delhi mandis; set empty to fetch all India).
- **Refresh schedule:** runs once daily at `07:30 IST` (`AGMARKNET_REFRESH_CRON`), or manually by an admin via `POST /api/admin/mandi-prices/refresh` (button available on `/admin`). When `AGMARKNET_MARKETS` is configured, each market/district is fetched via paginated `filters[district]` / `filters[market]` calls (with parent-district fallback for small markets like Pipliya Mandi/Daloda → Mandsaur), one failing mandi never stops the rest, and out-of-scope live rows are cleaned up after a fully successful refresh (sample rows are never touched).
- **Upsert & safety:** records are upserted by `(mandi_name, crop_name, variety, price_date)` with `source="Agmarknet (data.gov.in)"`, keeping original `commodity_name` alongside the mapped crop catalog name. On API failure, previously saved data is kept intact and errors are logged without the API key.
- **No-key fallback:** if `DATA_GOV_IN_API_KEY` is absent (or before the first live fetch), the app falls back to clearly labelled **`SAMPLE`** rows and never mixes sample rows with real rows.
- **Stale flag:** rows whose `priceDate` is earlier than today (IST) are flagged `stale=true` and display *"Data may be delayed / पुराना डेटा हो सकता है"*.

## Blueprint feature-coverage checklist

Mapping of `agriculture_startup_complete_project_blueprint.pdf` sections to this build.
Status labels follow the PDF exactly.

| PDF section | Feature | PDF status | In this build |
|---|---|---|---|
| 2.1 | Farmer registration (name, mobile OTP, village, district, language; no land docs) | Agreed | ✅ Built (provider-ready OTP with rate limits & BCrypt hashing; live SMS needs MSG91/Twilio + DLT keys) |
| 2.2 | Buyer registration (business name/location, crops purchased) | Agreed | ✅ Built |
| 2.3 | Transport provider + vehicles | Agreed | ✅ Built |
| 2.4 | Admin (users, moderation, verification, crop catalog, reports) | Agreed | ✅ Built |
| 3.1 | Farmer crop listings + photos + status | Agreed | ✅ Built (real JPG/PNG/WebP multipart upload up to 5 MB, max 5 photos, local disk via `FileStorageService` + legacy URL records supported) |
| 3.2 | Buyer purchase requirements + sample photos | Agreed | ✅ Built |
| 3.3 | Smart matching with reasons | Agreed | ✅ Built (rule-based) |
| 3.4 | Mandi price comparison with date/source | Agreed | ✅ Built (live Agmarknet/data.gov.in integration + daily refresh + admin trigger + stale flag + labelled SAMPLE fallback + offer comparison) |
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
- TODO before public launch:
  - Set GitHub repository default branch to `main` (**Settings → General → Default branch**).
  - Provision **MSG91/Twilio + India DLT** (`SMS_PROVIDER`, `SMS_API_KEY`, `SMS_SENDER_ID`, `SMS_TEMPLATE_ID`) for live SMS OTP and wire HTTP dispatch in `SmsOtpProvider`.
  - Add HTTPS hosting, automated MySQL backups, error monitoring, and S3/Cloudinary storage behind `FileStorageService`.
  - Publish Privacy Policy & Terms disclaimer (platform facilitates contact only; does not guarantee quality/payment).
  - Complete hyperlocal pilot validation (1 district, 2 crops, manually onboarded farmers + buyers) before opening publicly.

## Screenshots

_Add screenshots here after running locally (frontend demo tabs + API responses).
Placeholder only — no screenshots are claimed yet._

## Project structure

```
mvp/
  backend/    Spring Boot API (controller/service/repository/dto/entity/security/config)
  frontend/   React + Vite app (real API by default; optional labelled demo mode)
  api.http    API examples
  docker-compose.yml, .env.example
  README.md, RESUME.md, PUBLISH_ROADMAP.md, BUILD_NOTES.md
```
