# AgriConnect — Publish Roadmap

Current state: portfolio/pre-launch project on sample data. **Do not publish publicly yet.**
The blueprint itself says: validate with a small pilot first, then add complexity.

## Step 0 — Validate before publishing (most important)

- Pick **1 district, max 2 crops**. Personally onboard ~20 farmers + ~5 buyers/traders/FPO.
- Run matching manually on WhatsApp + spreadsheet for ~30 days; record real deals, price vs
  mandi, payment delays, repeat usage.
- Publish only if real deals close and users ask to repeat. Otherwise change crop/district/model.

## Step 1 — Product/legal basics before any public launch

- [ ] Final brand name, logo, domain (check trademark conflicts).
- [ ] Privacy policy + consent flow aligned with India's DPDP Act; collect only needed data;
      no land documents (per blueprint).
- [ ] Terms of use with clear disclaimer: platform facilitates contact only; it does **not**
      guarantee quality, payment, weighment or deal completion.
- [ ] Check state APMC / agricultural marketing rules for the pilot state before facilitating trade.
- [ ] Buyer and transport-provider verification process: what evidence, who checks, how the
      "verified" label is shown. Never label unverified users as verified.
- [ ] Moderation: report flow (backend exists), admin review process, spam/fraud handling,
      takedown of inappropriate listings/photos.
- [ ] **Payment/escrow:** do not collect or hold user money without legal + financial review
      (RBI/payment-aggregator rules). Recording payment status is fine; processing is not.

## Step 2 — Technical hardening

- [ ] Real OTP SMS provider (replace stub), OTP + login rate limiting, `OTP_DEV_MODE=false`.
- [ ] Strong `JWT_SECRET` from env/secret manager; HTTPS everywhere; CORS locked to real domain.
- [ ] Live mandi data: implement `AgmarknetMandiPriceProvider` (data.gov.in API key via env),
      scheduled refresh, stale-data handling, source attribution.
- [ ] Photo upload to object storage with type/size validation and scanning (today: URL records).
- [ ] Flyway enabled with complete migrations + `ddl-auto=validate`; DB backups + restore test.
- [ ] Structured logging, error monitoring, uptime/health checks (`/actuator/health` exists).
- [ ] Hindi (and pilot-region language) UI completion; test on low-end Android + slow network.
- [ ] Load/functional testing with pilot-sized data; fix N+1 queries if they appear.

## Step 3 — Hosting options (choose at pilot stage)

- Small VPS (e.g. 2 vCPU / 4 GB) running docker-compose (backend + MySQL) + static frontend
  hosting; or a PaaS (Render/Railway/Fly.io style) for backend + managed MySQL.
- Keep costs near-zero until pilot proves demand. No Kubernetes/microservices at this stage.

## Step 4 — Pilot launch, then expand

- Invite-only pilot in the chosen district; assisted onboarding (you/FPO/village agent help
  farmers list crops) — agritech adoption is phygital, not app-only.
- Measure: listings, matches contacted, deals closed, net price vs mandi, payment delay,
  repeat rate, buyer willingness to pay (success fee/subscription — free for farmers).
- Only after pilot metrics work: public launch, more districts/crops, pending blueprint
  features (weighment record, delivery updates) based on real user demand.
