# AgriConnect — Antigravity Handover (29 Dec 2026)

You are taking over the AgriConnect project from VS Code Copilot (its tokens finished). Do NOT redo completed work. First read `.github/muse-instructions.md`, `blueprint.pdf`, and `README.md`, then follow those rules for every task.

**Current branch:** `main` (Java 25 + Spring Boot 3.5.16; merged fast-forward from `appmod/java-upgrade-20261229125350`)

## Project

Direct farmer-buyer marketplace + farm management + transport, built exactly per `blueprint.pdf` status labels:

- Build Agreed/included + Optional features.
- Proposed/pending + Later = future scope only (digital weighment, delivery status, live GPS, weather, reminders, nearby services, community, govt schemes, advanced AI matching, receipt-photo entry).
- Excluded forever: land ownership documents, public auction/bidding, compulsory in-platform negotiation, detailed daily crop diary.
- Negotiation optional + private; direct phone/WhatsApp always allowed. Payment records only, no gateway/escrow. Voice expense confirm-before-save, never silent. Mandi prices show date/source; sample data never shown as live. Private deal/payment/farm data only for participants/owner. No fake users/metrics/claims.

Stack: **Java 25 + Spring Boot 3.5.16** + Spring Security/JWT + JPA, React + Vite, MySQL (Docker prod) + H2 (dev/test), Flyway migrations, Hindi/English UI, green-amber design system, mobile-first.

## Completed (Steps 0-9 + fixes, do not redo)

0. `muse-instructions` + `blueprint.pdf` in root.
1. Backend compiles, tests pass (upgraded to Java 25 + Spring Boot 3.5.16 in commit `59d41ac` on branch `appmod/java-upgrade-20261229125350`).
2. Core API flows verified, private deal access tightened.
3. Docker Compose MySQL+backend+frontend healthy, Flyway, prod profile env vars, demo seed dev-only, persistence verified. Local `.env` exists, gitignored, never commit/show it. Compose requires credentials, no weak defaults.
4. Frontend real auth (JWT, 401 logout, role-aware registration, protected routes, admin restricted, mock only `VITE_DEMO_MODE=true`).
5. Listings/requirements real APIs, filters/pagination, owner My records, create/edit/pause/close, contact only if sharing enabled.
6. Matching with Hindi/English reasons, private offers/counter/accept/reject participant-only, accept creates no deal, Flyway V3.
7. Deals `DRAFT` until both confirm then `AGREED`, status transitions server-checked, payment records `PENDING`/`PARTIALLY_PAID`/`PAID`, saved connections, private history, Flyway V4. 7.5. Profile management (`GET/PUT /api/users/me`, contact-sharing toggle, change password, no self role-change) + role-based navigation + full production UI redesign (landing/auth, role dashboards, marketplace cards/detail, matches/offers/deals timelines, profile, history, admin table, Lucide icons, mobile bottom nav, loading/empty/toast).
8. Farm management: seasons, expenses CRUD/category totals, harvest sales, profit, fertilizer + treatment history, voice/text expense confirm-before-save, farmer-only privacy, Flyway V6.
9. Transport + Admin: provider/vehicles/directory/estimate calculator/booking accept-reject with capacity check; admin counts/user controls/moderation with reasons/mandi price add-edit/crop catalog/reports/audit; removed listings cannot reopen; dev-only env-var admin bootstrap; Flyway V7. Fix: Add Vehicle form/directory visibility fixed, commit `2833d14`, worktree clean, farmer+buyer visibility browser-verified.

Run: start Docker Desktop, `docker compose up --build -d`, open `http://localhost:5173`. Stop: `docker compose down` (never `down -v`, deletes DB). Demo accounts only in dev/H2 profile; Docker prod register fresh accounts.

## Rules for every task

- One step at a time. Run backend tests + frontend build/test after each change, fix errors, browser-verify user flows, commit with clear message, summarize honestly (what verified, what not).
- Never commit `.env` or secrets. Never reset MySQL volume without asking. Keep disk space in mind (laptop disk filled once; ~9 GB freed).
- QA/test accounts exist in local MySQL volume; clean before publishing.

## Remaining steps (only when user asks, one at a time)

10. Photo upload for listings (file upload, validation, storage, display).
11. Provider-ready OTP (mobile OTP flow, provider interface, no fake OTP in prod).
12. Live mandi prices via Agmarknet/data.gov.in API key, with date/source + stale handling.
13. Hindi/mobile polish pass.
14. Tests/security hardening + QA data cleanup.
15. Final PDF audit + full-journey verification + publish readiness (hosting, HTTPS, backups, privacy/terms, pilot validation).

## First task now

Only verify takeover: run `git status` + `git log --oneline -5`, confirm worktree clean and `.env` ignored, run backend tests and frontend build, confirm Docker app opens at `localhost:5173`. Report results. Do not change code unless a build fails. Then wait for user's next instruction.
