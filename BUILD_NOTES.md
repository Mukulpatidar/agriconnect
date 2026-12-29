# Build Notes — AgriConnect

Date: 28 December 2026

## Scope decision

Built to the PDF blueprint (`agriculture_startup_complete_project_blueprint.pdf`) following its
status labels: Agreed/included + Optional features are built; Proposed/pending + Later
possibility items are documented as future scope in README; explicitly excluded items
(land documents, public auction, compulsory negotiation, daily diary) are not built.

## Verification performed in build environment

- **Frontend: PASS.** `npm install` + `npm run build` (Vite) succeeded.
  Output approx: `dist/index.html 0.40 kB`, JS bundle ~157 kB (gzip ~51 kB), CSS ~1.8 kB.
  (`node_modules/` and `dist/` removed after verification; regenerate with npm commands.)
- **Backend: NOT fully compiled in build environment.** Java/Maven were not preinstalled.
  Temurin JDK 17 was downloaded and all 76 Java source files passed a javac parse/syntax check
  (0 syntax errors after fixing one regex escape). However `mvn test` could not download
  Spring Boot dependencies because Maven Central was unreachable through the environment proxy
  (`Non-resolvable parent POM ... ClientProtocolException`), so dependency resolution,
  compilation against Spring APIs, and unit-test execution still need to be run by the user.

## Exact commands for user to verify backend

```bash
# Install JDK 25+ and Maven, then:
cd backend
mvn test                 # unit tests: matching, profit, voice-parse
mvn spring-boot:run      # http://localhost:8080  (H2 demo DB, seeded sample data)
# In another terminal:
curl http://localhost:8080/actuator/health
curl "http://localhost:8080/api/listings?crop=soybean"
```

Demo logins (sample data only, password `Demo@123`):
`farmer@demo.agriconnect`, `buyer@demo.agriconnect`,
`transport@demo.agriconnect`, `admin@demo.agriconnect`.

Frontend:

```bash
cd frontend
npm install
npm run dev              # http://localhost:5173 (demo mode works without backend)
npm run build
```

Docker (backend + MySQL):

```bash
cp .env.example .env     # fill values, never commit .env
docker compose up --build
```

## Known stubs / limitations (by design, documented)

- OTP is an in-memory stub; no SMS is sent. Dev mode returns the OTP in the response note —
  must be disabled (`OTP_DEV_MODE=false`) with a real SMS provider before any launch.
- Mandi prices are seeded SAMPLE data behind `MandiPriceProvider` adapter; Agmarknet
  data.gov.in integration is the documented next step.
- Photos are URL records; real file upload/object storage + scanning is a publish step.
- Flyway `V1__init.sql` covers core tables; remaining tables follow the same pattern and the
  migration must be completed before production use with `ddl-auto=validate`.
  Local/demo runs use Hibernate `ddl-auto=update`.
- Frontend runs in demo mode with mock data; wiring it to live API responses (fetch + JWT
  storage) is the next integration step. Vite dev proxy `/api -> localhost:8080` is configured.
- No rate limiting yet (OTP/login) — listed in PUBLISH_ROADMAP.md.
