# CineBot – Progress

| Item | Value |
| --- | --- |
| Last updated | 2026-12-10 |
| Current phase | **Wave 1 complete** (B1, B2, B3, B4, F1, F2, F2b, F3 and the D-042 fix merged); gate G1 passed (CI green on `5cfe155`). Next: IX-1 (integrator, before Wave 2), plan approved, starts on the owner's go-ahead |
| Overall v1 progress | Phases 0–1 done; Phase 2 (auth) done except the deployment cookie doc; booking, payment, membership and admin not started |

How to use this file (`ER-23`):
- Tick a task only when it is merged to `main` with tests passing.
- Add every decision to the **Decision log**, and every unresolved question to **Open questions**.
- Update *Last updated*, *Current phase* and the **Changelog** at the end of each working session or wave gate.
- Work is executed as parallel agent tasks (`AGENT-EXECUTION-PLAN.md`). Task IDs (W0-1, B5a, F4…) are shown next to each checklist item.
- A new integrator session starts with `INTEGRATOR-HANDOFF.md` (owner preferences, current state, per-wave routine).

---

## 1. Current State

| Area | State |
| --- | --- |
| Frontend | Home (hero + poster-row carousels), movie detail, cinema page, auth modal and guards, booking domain helpers; booking/checkout/admin pages still placeholders; 155 tests. Prototype kept in `frontend/prototype/` as reference |
| Backend | Domain rules (orphan, pricing, membership), catalogue and cinema APIs with Redis cache, rolling schedule and showtime APIs, auth and `/api/me`, demo seed (`local`/`demo` profiles); 579 tests |
| Database / cache | `V1__schema.sql` (full v1 schema + initial pricing policy), `V10__cinema_catalogue_columns.sql`; `docker-compose.yml` with PostgreSQL 16 + Redis 7 |
| Docs | `PRD.md`, `ARCHITECTURE.md`, `DESIGN.md`, `RULES.md`, `PROGRESS.md`, `IMPLEMENTATION-PLAN.md`, `AGENT-EXECUTION-PLAN.md`, `TERMS.md`, `WAVE-SUMMARY.md`, `INTEGRATOR-HANDOFF.md`, `api/`. Earlier drafts deleted by the owner |
| Agent rules | `.cursor/rules/*.mdc` (core, backend, Redis seat holds, migrations, frontend, testing) |
| Deployment | Local only: `docker compose up -d` runs PostgreSQL, Redis and the backend image with the demo seed (D-054). No server yet (I2) |

## 2. Roadmap

Legend: ⬜ not started · 🟨 in progress · ✅ done · ⏸ deferred

| Phase | Name | Agent wave / tasks | Status |
| --- | --- | --- | --- |
| 0 | Foundations | Wave 0: W0-1, W0-2, W0-3 | ✅ |
| 1 | Catalogue and schedule | Wave 1: B1, B2, B3, F1, F2, F2b | ✅ |
| 2 | Authentication | Wave 1: B4, F3 | 🟨 |
| 3 | One-page booking, holds (Redis), SSE seat events, app split | Wave 2: IX-1, B5a, B5b, F4 | ⬜ |
| 4 | Checkout and payment | Wave 3: B6, B7, F5 | ⬜ |
| 5 | Membership | Wave 3: B8, F6 | ⬜ |
| 6 | Admin | Wave 4: B9, B10, F7, F8 | ⬜ |
| 7 | Demo hardening and launch | Wave 4: B11; Wave 5: I1, I2 | ⬜ |
| 8 | Chatbot | — | ⏸ planned |
| 9 | Kiosk (staff check-in dropped, D-044) | — | ⏸ planned |

### Wave gates

| Gate | Status | Notes |
| --- | --- | --- |
| G0 – contract frozen, skeletons green | ✅ 2026-11-11 | Both branches merged; `mvnw verify` (20 tests) and the frontend checks (31 tests) pass locally and in GitHub Actions |
| G1 – domain, catalogue, auth | ✅ 2026-12-10 | All Wave 1 tasks merged; `mvnw clean verify` 579 tests and the frontend checks (155 tests) green locally and in GitHub Actions on `5cfe155`. Bugbot review of the whole wave: 2 findings fixed (unknown genres no longer cached; showtimes request no longer sends the device date) |
| G2 – booking core + security review | ⬜ | |
| G3 – payment, tickets, membership + security review | ⬜ | |
| G4 – admin and demo | ⬜ | |
| G5 – release | ⬜ | |

---

## 3. Phase Checklists

### Phase 0 – Foundations ✅

Contract (W0-1) ✅
- [x] `docs/api/openapi.yaml` v1.0.0 covering every v1 endpoint (public, booking, payment, auth, account, admin), with examples and error codes (`ER-24`). Redocly lint clean; `openapi-typescript` generates types.
- [x] `shared/fixtures/orphan-rule-cases.json` (30), `pricing-cases.json` (35), `membership-cases.json` (10 scenarios) (`ER-20`). Cross-checked with a reference implementation: 102/102 checks consistent.
- [x] Owner approved the contract and D-027…D-030; tagged `contract-v1.0.0`

Backend (W0-2) ✅
- [x] Spring Boot 3.5.16 project (Java 21, Maven wrapper) with the module packages from `ARCHITECTURE.md` §4 and every dependency
- [x] `docker-compose.yml` with PostgreSQL 16 and Redis 7 (AOF); profiles `local`, `test`, `demo`, `prod`
- [x] Flyway `V1__schema.sql` with the full v1 schema (`ARCHITECTURE.md` §5.2), including `sold_seats` and the extension columns (`bookings.channel`, `users.role` with `STAFF`, ticket check-in fields)
- [x] `ProblemDetail` error handling with every error code (`ARCHITECTURE.md` §9.2)
- [x] `Clock` bean, `Accept-Language` locale resolver, springdoc Swagger UI, `Instant` serialized with `+07:00`
- [x] `SecurityConfig` with the full authorization matrix (`ARCHITECTURE.md` §7.4)
- [x] Cross-module ports from `AGENT-EXECUTION-PLAN.md` §8, each with a `@Fallback` bean
- [x] Redis config, `LuaScriptRegistry`, Bucket4j (Redis), ShedLock (Redis)
- [x] Testcontainers base class (PostgreSQL + Redis); shared fixture reader
- [x] `.env.example` (`ARCHITECTURE.md` §12), `.gitattributes`

Frontend (W0-3) ✅
- [x] Remove the Figma asset plugin and unused dependencies (`@mui/*`, `@emotion/*`, `react-slick`, `react-dnd`, …); add every needed dependency
- [x] Structure from `ARCHITECTURE.md` §11; every route from `DESIGN.md` §7.1 with placeholder pages; prototype moved to `frontend/prototype/`
- [x] Generated API types; axios client (all headers, single-flight refresh); `X-Client-Id`
- [x] i18n with per-feature namespace files (`ER-16`) and `LanguageSwitcher`; MSW with per-feature handlers
- [x] Apply design-token fixes: contrast (`DESIGN.md` §3.3), new tokens (§3.2), type classes (§4.2)
- [x] Vietnamese fonts: Barlow Condensed (display), Be Vietnam Pro (body), JetBrains Mono, all with the `vietnamese` subset

Repo
- [x] Commit docs and `.cursor/rules` before launching any agent
- [x] GitHub Actions CI green: backend tests (Testcontainers) + frontend lint, typecheck, test, build
- [x] Root `README.md` with how to run locally

*Done when:* `docker compose up`, the backend and `pnpm dev` all run locally; CI is green; contract tagged `contract-v1.0.0`.

### Phase 1 – Catalogue and schedule ✅

- [x] B1: `OrphanSeatRule`, `PriceCalculator`, `MembershipPolicy` passing the shared fixtures
- [x] B2: seed loader: cinema, 5 rooms with layouts (`ARCHITECTURE.md` §5.5), genres, 10 now-showing + 5 coming-soon movies (VI/EN, D-052), snacks (D-053), 29 template slots
- [x] B2: catalogue APIs: movies list/detail, cinema, snacks (Redis cache `cb:cat:*`, 60 s)
- [x] D-042 fix: ended movies return empty days; their future showtimes return 404 `NOT_FOUND`
- [x] B3: showtimes by date, showtime detail; `RollingShowtimeJob` + startup run + lazy guard; simulated occupancy into `sold_seats` (`BR-25`, `BR-26`)
- [x] B3: room overlap exclusion constraint + test (`BR-22`)
- [x] F1: `orphanRule.ts` with the shared fixture, money/date formatters, error mapping, booking store
- [x] F2: Home (hero, tabs, genre chips, `MovieCard` with hover info), Movie detail (info, synopsis, trailer, `DateStrip`, `ShowtimeList`), Cinema page; `AgeBadge`, skeleton, empty and error states
- [x] F2b: home hero carousel and poster-row carousels with arrows (D-043)
- [x] TMDB attribution in the public footer (D-035)

*Done when:* moving the clock forward still gives 7 days of showtimes; coming-soon movies cannot be booked; VI/EN switches movie content.

### Phase 2 – Authentication 🟨 (deployment cookie doc pending)

- [x] B4: register, login, refresh rotation with reuse detection and grace window, logout (`ARCHITECTURE.md` §7)
- [x] B4: `/api/me` GET/PUT; rate limit on login; demo users
- [ ] Same-site cookie setup documented for deployment
- [x] F3: auth modal wired to the API, silent refresh on load, single-flight refresh, account menu, protected `/account` and `/admin`
- [x] Tests: reuse detection revokes the family; expired access token refreshes transparently

### Phase 3 – One-page booking, holds (Redis), SSE ⬜

- [ ] IX-1 (integrator): regenerate types from contract v1.1.0 + tag; frontend split into public and admin apps (`ARCHITECTURE.md` §11.1) with the isolation check; remove the admin links from the public footer and `AccountMenu`, add `/terms`; `SecurityConfig` (drop `/api/staff/**`, public seat-events, admin origin); new `SeatEventSource` port + `SeatInventory.publishExpired`
- [ ] B5a: Lua scripts `load_sold`, `snapshot`, `commit_hold`, `release_hold`, `extend_hold`, `claim_for_sale`, `mark_sold`, `publish_expired` (`ARCHITECTURE.md` §6.3)
- [ ] B5a: `RedisSeatInventory` + `SeatHoldCoordinator` (optimistic row versions, 3 retries, orphan rule in Java) (`ARCHITECTURE.md` §6.4)
- [ ] B5a: sold mirror + `SoldSetReconcileJob`; pub/sub seat events + `RedisSeatEventSource`; Redis health indicator
- [ ] B5b: seat-map endpoint (PG sold + Redis holds, `inventoryAvailable`, `HELD_BY_YOU`); SSE `GET /showtimes/{id}/seat-events` (`ARCHITECTURE.md` §6.9)
- [ ] B5b: `POST /bookings` with seats **and snacks** (one active hold per owner, booking token, price and VIP snack snapshot), release, `HoldExpiryJob` + `publishExpired`
- [ ] B5b: `PUT /bookings/{id}/snacks` (kept for chat), `PUT /customer`; `503 SEAT_SERVICE_UNAVAILABLE`
- [ ] F4: one booking page (ticket counters, `SeatMap` per `DESIGN.md` §6.3, `SnackPicker` below the map, `BookingSummaryBar` with "Book"), SSE seat events (no polling), 409/422/503 handling, selection restored after going back
- [ ] Tests: 20 concurrent holds → 1 winner; A3/A5 race never leaves an orphan; version-conflict retry; Redis flushed → mirror rebuilt; Redis down → 503, read-only seat map and `inventory` event; seat events reach the right showtime with no booking ids

### Phase 4 – Checkout and payment ⬜

- [ ] B6: `POST /payments` (requires both confirmations `BR-20a`, extends the hold by 2 minutes), `PaymentGateway` with Mock and VNPay sandbox
- [ ] B6: VNPay IPN (idempotent), return URL, `PaymentReconciliationJob`
- [ ] B6: `confirmPaid` per `ARCHITECTURE.md` §6.6: claim in Redis, insert `sold_seats` (PK backstop), tickets, points, email outbox, then `mark_sold`
- [ ] B6: late payment handling (`BR-14`), `NEEDS_ATTENTION` path
- [ ] B7: tickets with QR tokens; email templates VI/EN + `EmailOutboxJob`; guest lookup with rate limit (`BR-21`)
- [ ] F5: checkout stepper (guest 3 steps / member 2 steps) in the reference layout, `OrderSummary`, age + terms confirmations, Terms page, "Change seats or snacks" (release), payment options with test banner, result page polling, `TicketCard` with print CSS, Demo Pay page, lookup page, hold-expired dialog
- [ ] Tests: duplicate IPN; late IPN (both branches); expired hold cannot pay; confirm while Redis is down sells exactly once

### Phase 5 – Membership ⬜

- [ ] B8: point ledger EARN on confirmation; REVERSAL on admin refund (`BR-16`, `BR-17`)
- [ ] B8: VIP grant on confirmation + `VipEvaluationJob` for renewal and lapse (`BR-18`)
- [ ] B8: `/api/me/membership`, `/api/me/bookings`
- [ ] F6: account tabs (Profile, My bookings, Points & VIP with `VipProgress`), Membership page
- [ ] Tests with a fixed `Clock`: threshold crossing, 12-month expiry, renewal

### Phase 6 – Admin ⬜

- [ ] B9: movies, snacks, rooms (generator, block seats at room level), seed protection (`SEED_PROTECTED`), audit log
- [ ] B10: dashboard, showtimes, templates + regenerate, pricing, bookings (refund: delete `sold_seats`, refresh the Redis sold mirror)
- [ ] F7 / F8: admin layout (from the prototype) and pages per `DESIGN.md` §8.5 in the admin app (`admin.<domain>`), including the showtime timeline with 5 room lanes
- [ ] Tests: role protection; overlap rejection; pricing change does not affect existing bookings; refund frees the seats

### Phase 7 – Demo hardening and launch ⬜

- [ ] B11: `DemoResetJob` (`BR-26`) including Redis cleanup; demo accounts (VIP, almost-VIP, admin)
- [ ] "Test payment" banners, footer disclaimer, admin demo credentials on the login page
- [ ] I1: frontend against the real backend; Playwright E2E; contract diff check in CI
- [ ] I2: deploy on the VPS (D-050): Docker Compose with Caddy (TLS, `dist/public` on `<domain>`, `dist/admin` on `admin.<domain>`, `/api/*` proxied with SSE streaming), backend, PostgreSQL 16, Redis 7; firewall; nightly `pg_dump`; SSE proxy check passed; SMTP; VNPay sandbox IPN URL
- [ ] I2: uptime monitor; README with architecture diagram, state machine, concurrency explanation, screenshots, demo credentials
- [ ] *Done when:* the site has worked unattended for 3 consecutive days with bookable showtimes every day

### Phase 8 – Chatbot ⏸ (planned)

Prerequisites already in v1: `ER-01`, `ER-05`, `ER-17`, booking token, domain events, `bookings.channel`, the SSE seat stream `/api/showtimes/{id}/seat-events` (D-047).

- [ ] FAQ content: `faq_entries` + translations + admin page (can be pulled forward as a v1 stretch goal)
- [ ] `SeatSuggestionService` (can be pulled forward as a v1 "Suggest best seats" button)
- [ ] `chat` module: guardrails (rate limit, budget, scope), `IntentRouter`, rule handlers, answer cache (Redis), FAQ retrieval (pgvector), `LlmClient`, `ChatToolRegistry` (`ARCHITECTURE.md` §10.1)
- [ ] `chat_sessions`, `chat_messages`, `llm_usage_daily` migration; usage dashboard in admin
- [ ] FE: chat widget per `DESIGN.md` §11.1, reusing booking components in compact mode; checkout handoff
- [ ] Tests: the LLM never answers prices without a tool call; budget cap switches to rule-only mode; chat bookings obey `BR-08`

### Phase 9 – Kiosk ⏸ (planned)

Prerequisites already in v1: ticket `qr_token`/`admits`, booking token, one app per subdomain (`ER-26`). Staff check-in is dropped (D-044).

- [ ] Migration: `kiosk_devices`, `ticket_events` (`ARCHITECTURE.md` §10.2)
- [ ] Kiosk device registration in admin; device-token authentication
- [ ] Kiosk lookup + print endpoints (`BR-K-01`…`BR-K-03`)
- [ ] FE: kiosk app on `kiosk.<domain>` per `DESIGN.md` §11.2 (thermal print layout); isolation check also for the kiosk build
- [ ] Decide: print couple-seat tickets as 1 or 2? (see open question Q4)

---

## 4. Decision Log

| ID | Date | Decision | Status |
| --- | --- | --- | --- |
| D-001 | 2026-11-11 | Backend Java 21 + Spring Boot (Maven); PostgreSQL | Confirmed by owner |
| D-002 | 2026-11-11 | Frontend builds on the existing prototype stack (Vite, React, Tailwind v4, shadcn/ui) | Confirmed by owner |
| D-003 | 2026-11-11 | One cinema, 5 rooms; schema supports multiple cinemas | Confirmed by owner |
| D-004 | 2026-11-11 | Ticket options: Adult, Student HSSV-U22, Couple seat; seat types single and couple only | Confirmed by owner |
| D-005 | 2026-11-11 | Adult price by day type: discount day (Tue) 45k / weekday 55k / weekend 65k; student fixed; couple = 2 × adult + 10k | Confirmed by owner |
| D-006 | 2026-11-11 | Student price = 45,000 | Confirmed by owner |
| D-007 | 2026-11-11 | Seat rows contiguous, no aisles; couple seats in the back row(s) | Confirmed by owner |
| D-008 | 2026-11-11 | Orphan-seat rule with the "all but one, contiguous" exception (`BR-08`) | Confirmed by owner |
| D-009 | 2026-11-11 | Hold seats on seat confirmation (not per click, not at payment) | Confirmed by owner; confirmation point moved to "Book" by D-045 |
| D-010 | 2026-11-11 | Hold duration 10 minutes (earlier PRD draft: 15) | Confirmed by owner |
| D-011 | 2026-11-11 | Payment: VNPay sandbox + Demo Pay; IPN-only confirmation | Confirmed by owner |
| D-012 | 2026-11-11 | No customer cancellation; admin-only manual refund | Confirmed by owner |
| D-013 | 2026-11-11 | Points: 5% of the ticket subtotal, snacks excluded, members only | Confirmed by owner |
| D-014 | 2026-11-11 | One tier (VIP) with 12-month validity | Confirmed by owner |
| D-015 | 2026-11-11 | VIP threshold 50,000 points / 12 months; benefit 15% off snacks (rounded down to 1,000 VND) | Confirmed by owner (rounding chosen for the owner) |
| D-016 | 2026-11-11 | JWT access token + rotating refresh token with reuse detection | Confirmed by owner |
| D-017 | 2026-11-11 | Rolling showtimes (7-day window) + nightly demo reset | Confirmed by owner |
| D-018 | 2026-11-11 | Chatbot and kiosk deferred; v1 includes extension hooks (`ARCHITECTURE.md` §10) | Confirmed by owner |
| D-019 | 2026-11-11 | Couple seat = 1 ticket with `admits = 2` until check-in exists | Confirmed by owner |
| D-020 | 2026-11-11 | **Redis holds the seats (TTL + Lua), PostgreSQL records sales (`sold_seats`)**; `showtime_seats` table dropped; PG primary key is the final double-sale guarantee (`ARCHITECTURE.md` §6) | Confirmed by owner (replaces "no Redis in v1") |
| D-021 | 2026-11-11 | Docs language: English | Assumed (CV audience) |
| D-022 | 2026-11-11 | Concurrency in Redis via optimistic row versions + retries, not a distributed lock; orphan rule runs only in Java | Proposed by design, accepted with D-020 |
| D-023 | 2026-11-11 | Redis outage: holds return `503 SEAT_SERVICE_UNAVAILABLE`, seat map read-only; confirmations still work via the PG primary key | Proposed by design, accepted with D-020 |
| D-024 | 2026-11-11 | Contract-first API (`docs/api/openapi.yaml`), generated TS types, MSW mocks (`ER-24`) | Accepted |
| D-025 | 2026-11-11 | Build executed by parallel Grok 4.7 high fast agents in waves with file ownership and integrator gates (`AGENT-EXECUTION-PLAN.md`) | Accepted; model changed by D-051 |
| D-026 | 2026-11-11 | Blocked seats are room-level (`seats.is_active=false`), not per showtime | Accepted with D-020 |
| D-027 | 2026-11-11 | Membership details: reversal expires with its earn; renewal extends from the old expiry; earning while VIP does not extend; lapse clears `vip_since`; 01:00 evaluation gap accepted (`BR-17`, `BR-18`) | Confirmed by owner |
| D-028 | 2026-11-11 | Snack quantity 1–10 per line, max 20 lines (`BR-19a`); password 8–72 chars with a letter and a digit; VN mobile phone pattern | Confirmed by owner |
| D-029 | 2026-11-11 | New error codes `INVALID_CREDENTIALS`, `EMAIL_TAKEN`, `RESOURCE_IN_USE`, `CUSTOMER_INFO_REQUIRED`, `INTERNAL_ERROR`; payment start returns 503 when Redis is down | Accepted (W0-1) |
| D-030 | 2026-11-11 | A `PENDING_PAYMENT` booking cannot start a second payment (409); it returns to `HOLDING` only via a failed IPN, reconciliation, or a Demo Pay failure | Accepted (W0-1) |
| D-031 | 2026-11-11 | Rate limits (operational, `cinebot.rate-limits.*`): login 10/min per IP, register 5/min per IP, booking lookup 5/min per IP (`BR-21`), hold creation 20/min per owner | Proposed by integrator; owner may change |
| D-032 | 2026-11-11 | Spring Boot 3.5.x (not 4.x) for library compatibility (springdoc, ShedLock, Bucket4j); pnpm 12.4.2, Node 22 | Accepted (W0-2, W0-3) |
| D-034 | 2026-11-11 | Cinema seed: **CineBot Lumière**, `123 Đường Demo, Quận 1, TP.HCM`, hotline `028 0000 0000`, opening hours `08:30 – 24:00` (clearly fictional demo values) | Confirmed by owner |
| D-035 | 2026-11-11 | Seed movies: 15 real films (10 now showing, 5 coming soon), drafted by the integrator with verified official YouTube trailers, approved by the owner before B2 runs. Posters/backdrops are TMDB image URLs with TMDB attribution in the footer (added by the integrator after F1 merges, since F1 owns `common`) | Confirmed by owner; list approved 2026-12-10 (D-052) |
| D-036 | 2026-11-11 | Port amendment before Wave 1: `CatalogQueryService.findMovieBySlug` and `findMovieDisplay` (`MovieDisplayInfo` for `MovieRef`); fallback tests split per port; `templates.json` moved from B3 to B2 | Integrator |
| D-037 | 2026-11-11 | The BR-26 walk-in sale is one `CONFIRMED` booking (channel `ADMIN`) that may exceed the 8-unit cap of BR-05, and is the only writer of `sold_seats` besides `confirmPaid` (ER-10) | Integrator (needed by BR-26) |
| D-038 | 2026-11-11 | Refresh rotation: the successor token is HMAC-SHA256(parent, JWT secret) so the 10-second grace retry can re-send the same cookie without storing raw tokens; only hashes are stored. Post-grace reuse returns `TOKEN_REUSED` | Accepted at review (B4) |
| D-039 | 2026-11-11 | Registration requires a phone number (the contract's `RegisterRequest` requires it) | Contract |
| D-040 | 2026-11-11 | Ticket prices come from the pricing policy in force at the **showtime start** (`PricingService.quote(startsAt)`); BR-04 still snapshots that price into the booking at hold time | Confirmed by owner |
| D-041 | 2026-11-11 | A qualifying member purchase after `vipUntil` but before the 01:00 evaluation **renews from the old `vipUntil`** (same result as the job; `vipSince` unchanged; event `VIP_RENEWED`). B1's `MembershipPolicy.confirm` currently grants a new period from the purchase – **B8 must change it** | Confirmed by owner |
| D-042 | 2026-11-11 | Future showtimes of a movie that becomes `ENDED` are **hidden** from customer endpoints (like coming-soon: empty days; `getShowtime` of a future showtime → 404 `NOT_FOUND`). Implemented by the D-042 fix task before G1 | Confirmed by owner |
| D-043 | 2026-11-11 | Home page: hero carousel (one now-showing movie at a time, arrows + dots, no autoplay) and a horizontal poster-row carousel with arrows instead of the grid (`DESIGN.md` §8.1). Implemented by a small follow-up task **F2b** (owns `pages/HomePage.tsx`, `features/movies/**`) in parallel with B2 | Confirmed by owner |
| D-044 | 2026-12-10 | **Staff check-in dropped** (FR-CHECKIN, BR-K-04…06, `/api/staff/**`). Tickets are checked manually at the entrance. `STAFF` role and `CHECKED_IN` / `checked_in_at` stay in the frozen V1 schema and contract as reserved, unused values. Kiosk (lookup + print) stays planned | Confirmed by owner |
| D-045 | 2026-12-10 | **One booking page**: ticket counts, seat map, snacks below the map (reference: Cinestar), fixed summary bar. The hold is created when the customer clicks **"Book" (Đặt vé)**, with seats and snacks in one `POST /api/bookings` (`BR-09`); the countdown starts on checkout; going back from checkout releases the hold and restores the selection (`BR-10`) | Confirmed by owner |
| D-046 | 2026-12-10 | Checkout follows the reference layout and requires **two confirmations** (age rating, terms) on the first step of each flow, validated on payment start (`BR-20a`); new static **Terms page** `/terms` | Confirmed by owner (Terms text: D-049) |
| D-049 | 2026-12-10 | **Terms page text** drafted by the integrator at the owner's request in `TERMS.md` (VI/EN). Every clause restates an existing rule (booking, holds, prices, payment, no customer refunds, age ratings, entry, membership, personal data, demo nature); no new business rules. F5 copies it into the `legal` i18n namespace | Owner delegated the text |
| D-050 | 2026-12-10 | **Self-hosted on one VPS** with Docker Compose: Caddy (TLS, static apps per host, `/api/*` proxy that streams SSE), backend, PostgreSQL 16, Redis 7; only 80/443 public; nightly `pg_dump` off the VPS. Replaces the managed-hosting suggestions (Vercel, Railway, Neon, Upstash). Caddy, the firewall and backup details are integrator proposals (`ARCHITECTURE.md` §14, ADR 014) | Owner chose the VPS; details proposed |
| D-051 | 2026-12-10 | Worker agents run **Grok 4.7 xhigh** (`grok-4.7-xhigh`) from the rest of Wave 1 on, because `grok-4.7-high-fast` (D-025) is no longer offered | Confirmed by owner |
| D-047 | 2026-12-10 | **Seat-map freshness via SSE** (`GET /api/showtimes/{id}/seat-events`), no polling. Redis pub/sub → one pattern subscription per instance → `SseEmitter`s; reload on every (re)connect; `publish_expired.lua` announces TTL expiries; events carry no booking ids (`ER-10b`). Operational defaults: heartbeat 15 s, emitter timeout 30 min, per-IP stream cap (`cinebot.sse.*`) | Owner chose SSE; mechanics proposed by integrator |
| D-048 | 2026-12-10 | **Admin (and later kiosk) on their own subdomains** (`admin.<domain>`, `kiosk.<domain>`) as separate builds; the public bundle has no admin code or links, enforced by a CI check (`ER-26`). Host-only refresh cookies give each app its own session. Server-side authorization is unchanged and remains the real protection. The admin URL is published only in the README | Confirmed by owner (no public admin link) |
| D-052 | 2026-12-10 | **Seed movies approved** (resolves Q3). Now showing: Toy Story, The Lion King, Big, Remember the Titans, Home Alone, Forrest Gump, Jurassic Park, Man on Fire, The Matrix, Pulp Fiction. Coming soon: My Neighbor Totoro, Cast Away, The Green Mile, Training Day, Saving Private Ryan. Age ratings mapped from the US ratings (G→P, PG→K, PG-13→T13, R→T16/T18); now-showing `releaseDate` = original release date; coming-soon `release_offset_days` +7/+14/+21/+28/+35; 14 genre codes; 29 daily template slots across the 5 rooms. Full values live in B2's seed files | Confirmed by owner |
| D-053 | 2026-12-10 | **Seed snack menu:** `COMBO_SOLO` (1 popcorn M + 1 soft drink L) 99,000; `COMBO_COUPLE` (1 popcorn L + 2 soft drinks L) 129,000; `POPCORN_M` 59,000; `POPCORN_L` 79,000; `DRINK_L` 45,000; `WATER` (500 ml) 20,000. Combos first; `imageUrl` null until images are chosen. Fixture codes and prices unchanged | Confirmed by owner (proposed by integrator) |
| D-054 | 2026-12-10 | **Backend image and long-running local stack brought forward from I2.** `backend/Dockerfile` (multi-stage Maven/JDK 21 → JRE 21, non-root, no tests in the image build) and a `backend` service in `docker-compose.yml` (profile `local`, seeds on start, healthchecks, `restart: unless-stopped`, waits for healthy PostgreSQL and Redis; Redis gets `noeviction`). `POSTGRES_PORT` / `BACKEND_PORT` choose the host ports. I2 keeps the VPS part (`deploy/compose.prod.yml`, Caddy, secrets, backups) and reuses this image | Requested by owner |
| D-033 | 2026-11-11 | Schema details beyond §5.2: CHECKs on booking code length 8, `tickets.admits` in (1, 2), email types, discount day Mon–Fri, locales `vi`/`en`; `booking_snacks` PK `(booking_id, snack_id)`; FK lookup indexes | Accepted at G0 |

## 5. Open Questions

| ID | Question | Needed by |
| --- | --- | --- |
| ~~Q1~~ | ~~Confirm the assumed values D-006, D-008, D-010, D-015, D-019~~ — resolved 2026-11-11, all confirmed | — |
| Q2 | Is VNPay sandbox registration done? (Needs a merchant sandbox account: TMN code + hash secret.) | Phase 4 / Wave 3 |
| ~~Q3~~ | ~~Approve the drafted list of 15 seed movies (D-035)~~ — resolved by D-052 | — |
| Q4 | Kiosk: what does "STT" mean (print sequence, ticket index in a booking, or queue number)? Should couple-seat tickets print as 1 or 2 tickets? | Phase 9 |
| Q5 | Kiosk verification: last 4 digits of phone (assumed) or OTP? | Phase 9 |
| Q6 | Chatbot LLM provider and monthly budget | Phase 8 |
| Q7 | Hosting decided (D-050: self-hosted VPS). Still open: the domain name (with `admin.<domain>`, D-048) and the VPS provider/size | Phase 7 / Wave 5 |
| ~~Q8~~ | ~~Delete or archive the earlier drafts~~ — resolved: the owner deleted both | — |
| ~~Q9~~ | ~~Cinema name, address and hotline~~ — resolved by D-034 | — |
| ~~Q10~~ | ~~Pricing policy instant~~ — resolved by D-040 | — |
| ~~Q11~~ | ~~Purchase in the VIP gap~~ — resolved by D-041 | — |
| ~~Q12~~ | ~~Future showtimes of an `ENDED` movie~~ — resolved by D-042 | — |
| Q13 | API error code for a booking request with no seats (`VALIDATION_FAILED` proposed) | Wave 2 (B5b) |
| ~~Q14~~ | ~~Terms page content~~ — resolved by D-049 (`TERMS.md`) | — |

## 6. Risks

| Risk | Impact | Mitigation |
| --- | --- | --- |
| Single VPS down, disk lost or not patched | Demo offline or data lost | Compose restart policies, uptime monitor, nightly `pg_dump` copied off the VPS, firewall with only 80/443 + key-only SSH, regular updates (`ARCHITECTURE.md` §14) |
| Redis restart or eviction loses holds | Customers mid-checkout lose their seats | AOF persistence; `noeviction` policy; `extend_hold` returns `LOST` → clear message; PG primary key prevents double sale |
| Redis provider limits (free tier commands/day) | Holds fail under load spikes | Lua keeps round trips low; 503 path keeps browsing alive; paid tier if needed |
| VNPay sandbox downtime or IPN not reachable | Payments stuck | Demo Pay always available; reconciliation job |
| Third-party cookie blocking | Users logged out on every reload | Same-site `/api` proxy per app (`ARCHITECTURE.md` §7.2) |
| Reverse proxy or CDN buffers or cuts SSE | Seat maps stop updating live | Heartbeat, auto-reconnect with full reload; SSE proxy check before launch (`ARCHITECTURE.md` §14) |
| Many open seat maps exhaust server connections | Slow or refused streams | Per-IP cap, 30-min emitter timeout, one Redis subscription per instance; virtual threads |
| Parallel agents diverge or conflict | Rework, broken merges | Contract first, ports first, shared fixtures, file ownership, wave gates (`AGENT-EXECUTION-PLAN.md`) |
| Scope creep from chatbot/kiosk ideas | v1 never ships | Strict phase gates; planned modules stay ⏸ until Phase 7 is done |
| Vietnamese diacritics unsupported by the prototype fonts | Broken typography in VI | Verify in Phase 0; swap fonts (`DESIGN.md` §4.1) |

## 7. Changelog

| Date | Change |
| --- | --- |
| 2026-12-10 | **Backend packaged (D-054).** `backend/Dockerfile`, `backend/.dockerignore`, `backend` service in `docker-compose.yml` with healthchecks and restart policies; `docker compose up -d` now runs PostgreSQL, Redis and the backend with the demo seed loaded. Verified: image builds, all three services healthy, catalogue APIs and demo login work, data survives `down`/`up`. Docs: `README.md`, `backend/README.md`, `.env.example`, I2 card, handoff, wave summary. |
| 2026-12-10 | **Wave 1 completed, gate G1 (local).** Merged the D-042 fix (schedule), B2 (catalogue, cinema, room layouts, Redis catalogue cache, `V10`, demo seed: 15 movies, 14 genres, 6 snacks, 29 template slots) and F2b (hero and poster-row carousels). Integrator: TMDB attribution in the footer; Bugbot review of the whole wave with 2 fixes (unknown genre codes not cached in Redis; the movie page lets the server pick the first showtime day); footer cinema links named by their visible text (worker fix). Docs: `openapi.yaml` (ended movies return empty days, `getShowtime` 404), `ARCHITECTURE.md` (§5.2 V10 columns, §6.2 `cb:cat:*` keys), `DESIGN.md` §8.1 (hero tag and fallbacks), D-042 wording. Backend 579 tests, frontend 155 tests. D-052, D-053 |
| 2026-12-10 | **Terms text and VPS hosting.** Added `TERMS.md` (D-049, resolves Q14); Q8 resolved (owner deleted the earlier drafts); self-hosted VPS (D-050): `ARCHITECTURE.md` §11.1, §12, §14 rewritten with the SSE proxy check, ADR 014; `IMPLEMENTATION-PLAN.md` §9; I2 card; risks; Q7 narrowed to the domain and VPS provider. Refreshed `INTEGRATOR-HANDOFF.md` §2 (Wave 1 is pushed; the abandoned 2026-11-18 design commit is noted). |
| 2026-12-10 | **Design change D-044…D-048** (docs only; code follows in IX-1 and Wave 2–4 tasks). Dropped staff check-in; one-page booking with the hold on "Book" (seats + snacks); checkout confirmations and Terms page; SSE seat events instead of polling; admin/kiosk on their own subdomains. Updated `RULES.md` (BR-09, BR-10, BR-12, BR-20a new, BR-27, BR-28, ER-10b new, ER-14, ER-25, ER-26 new, §3.2), `PRD.md`, `ARCHITECTURE.md` (§3, §4.1, §5.2, §6.3–6.9, §7, §8, §9.1, §10, §11.1 new, §12–15, ADR 011–013), `DESIGN.md` (§6.2, §6.3, §7, §8.2–8.5, §11), `IMPLEMENTATION-PLAN.md`, `AGENT-EXECUTION-PLAN.md` (IX-1 new; B5a, B5b, F4, B6, F5, F7, F8, I1, I2; ports `SeatEventSource`, `publishExpired`), contract `openapi.yaml` v1.1.0 + `api/README.md`, `.cursor/rules`. Q14 added. |
| 2026-11-11 | **Wave 1 (6/7) merged.** B1 (domain rules, `PricingService`, 75/75 fixture cases), B3 (rolling schedule, walk-in occupancy, showtime APIs), B4 (auth, rotation, `/api/me`, demo users), F1 (booking domain, money, errors, countdown, store), F2 (home, movie detail, cinema page), F3 (auth modal, store, guards). The runner put all six agents in the main checkout; the integrator sorted the work into per-task commits by ownership. Integrator fixes: localised dialog close label and overlay ref, removed F2's test-only `QueryGate`, allowed CORS preflight through the auth guard. D-037…D-039, Q10…Q13. |
| 2026-11-11 | **Wave 1 prepared.** Owner chose the cinema values (D-034) and the seed-movie approach (D-035). Integrator amended `CatalogQueryService` (D-036), split the fallback tests per port, moved `templates.json` to B2. Launched B1, B3, B4, F1, F2, F3; B2 waits for the movie list. |
| 2026-11-11 | **W0-2 and W0-3 merged.** Backend skeleton (Spring Boot 3.5.16, V1 schema, ports with fallbacks, security, Redis infrastructure, 20 tests) and frontend skeleton (TypeScript, routes, API client, i18n, MSW, tokens and fonts, 31 tests). Added root `README.md`. Doc updates: `AGENT-EXECUTION-PLAN.md` §1.2 (pnpm 12, Node 22), W0-2 card, §8 record fields and fallback values; `ARCHITECTURE.md` §6.2 (rate-limit and ShedLock keys), §12 (profiles). D-031…D-033, Q9. |
| 2026-11-11 | **W0-1 done.** Added `docs/api/openapi.yaml` (v1.0.0), `docs/api/README.md`, `redocly.yaml`, and the three shared fixture files. Clarified `BR-17`, `BR-18`, `BR-19a`, `BR-20`; added error codes to `ARCHITECTURE.md` §9.2 (D-027…D-030). |
| 2026-11-11 | **Redis seat holds.** Owner confirmed all v1 decisions and chose Redis for holds. Updated `IMPLEMENTATION-PLAN.md` (rewritten), `ARCHITECTURE.md` (§6 rewritten, `sold_seats`, Redis everywhere, ADR 002/003/003a/010), `RULES.md` (BR-07, BR-09–BR-11, BR-19 rounding, ER-09, ER-10, ER-10a, ER-14, ER-16, ER-20, ER-21, ER-24, ER-25), `PRD.md` (confirmed values, FR-BKG-06a, NFRs), `DESIGN.md` (inventory-unavailable state, room-level blocked seats). Added `AGENT-EXECUTION-PLAN.md` and `.cursor/rules/*.mdc`. |
| 2026-11-11 | Created `PRD.md`, `ARCHITECTURE.md`, `DESIGN.md`, `RULES.md`, `PROGRESS.md` from the planning discussion. Tightened the `BR-08` exception (contiguous selection) and corrected orphan test case 7. |
| 2026-11-11 | Created `IMPLEMENTATION-PLAN.md` (detailed v1 plan). |
| 2026-09-26 | `PRD-CinemaBooking.md` (first Vietnamese PRD draft). |
