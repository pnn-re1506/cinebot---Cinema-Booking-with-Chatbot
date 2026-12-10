# CineBot – Architecture

| Item | Value |
| --- | --- |
| Status | v1.2 – Redis seat holds, SSE seat events, one app per subdomain, no staff check-in (D-044…D-048) |
| Last updated | 2026-12-10 |
| Related | `PRD.md` (scope), `RULES.md` (BR/ER rules), `DESIGN.md` (UI), `PROGRESS.md` (status) |

---

## 1. Principles

1. **Modular monolith.** One Spring Boot application split into feature modules. It is simple to run, deploy and explain, and modules can be extracted later if ever needed.
2. **One set of use cases, many channels.** Web, chatbot and kiosk call the same application services (`ER-01`). Channels differ only in presentation.
3. **Two stores, clear ownership.** Redis owns temporary **holds**. PostgreSQL owns **sales** and is the final guarantee: the `sold_seats` primary key makes double selling impossible even if Redis loses data (`ER-09`, `ER-10`).
4. **Server is the authority** for prices, availability and rules (`ER-03`).
5. **Testable time.** An injected `Clock` drives holds, the rolling window and VIP expiry (`ER-06`).
6. **Demo-first operations.** Self-healing data (rolling showtimes, nightly reset) keeps the public demo usable without maintenance.

## 2. Technology Stack

| Layer | Choice | Notes |
| --- | --- | --- |
| Backend language/runtime | Java 21 (LTS) | |
| Framework | Spring Boot (latest stable at project start) | Web, Validation, Data JPA, Security, OAuth2 Resource Server (JWT), Mail, Actuator |
| Build | Maven | |
| Database | PostgreSQL 16 | Extensions: `btree_gist`, `pgcrypto` |
| In-memory store | Redis 7 (Spring Data Redis, Lettuce) | Seat holds (Lua scripts), sold-seat mirror, pub/sub, rate limits, ShedLock, catalogue cache |
| Migrations | Flyway | `ddl-auto=validate` (`ER-07`) |
| Mapping | MapStruct | Lombok optional |
| API docs | springdoc-openapi | Swagger UI at `/swagger-ui` |
| Rate limiting | Bucket4j (Redis / Lettuce backend) | Works across instances |
| Job locking | ShedLock (Redis provider) | Each scheduled job runs once even with several instances |
| QR codes | ZXing | |
| Email | Spring Mail + Thymeleaf | Outbox pattern |
| Tests | JUnit 5, AssertJ, MockMvc, Testcontainers | |
| Frontend | Vite, React 18, TypeScript, Tailwind v4, shadcn/ui | From the existing prototype |
| Frontend data | TanStack Query, Zustand, axios, react-i18next, react-hook-form + zod | |
| Frontend tests | Vitest (+ Playwright optional) | |
| CI | GitHub Actions | Backend tests with Testcontainers, frontend lint/typecheck/test/build |

## 3. System Context

```mermaid
flowchart LR
    Customer((Customer)) --> PUB
    Admin((Admin)) --> ADM
    KioskDev((Kiosk device - planned)) -.-> KIO

    subgraph Frontend [React apps - one build per subdomain]
        PUB[Public app<br/>domain<br/>+ chat widget planned]
        ADM[Admin app<br/>admin.domain]
        KIO[Kiosk app - planned<br/>kiosk.domain]
    end

    PUB & ADM -- "HTTPS /api (same origin via proxy)<br/>+ SSE seat events" --> API
    KIO -.-> API

    subgraph Backend [Spring Boot modular monolith]
        API[REST controllers] --> SVC[Application services]
        SVC --> DB[(PostgreSQL<br/>source of truth, sold seats)]
        SVC --> RD[(Redis<br/>holds, sold mirror, pub/sub,<br/>rate limits, job locks)]
        JOBS[Scheduled jobs] --> SVC
        CHAT[chat module - planned] -.-> SVC
    end

    SVC -- "signed redirect URL" --> VNP[VNPay sandbox]
    VNP -- "IPN" --> API
    SVC --> SMTP[SMTP provider]
    CHAT -.-> LLM[LLM provider - planned]
```

## 4. Backend Structure

### 4.1 Modules

```
com.cinebot
├── common        config, security, error handling (ProblemDetail), i18n, Clock, ids, rate limiting
├── auth          register, login, refresh rotation, logout
├── user          profile, my bookings
├── catalog       movies, translations, genres, credits
├── cinema        cinema, rooms, seats, layout generator
├── schedule      showtimes, templates, rolling generator, simulated occupancy
├── pricing       pricing policies, PriceCalculator
├── booking       SeatInventory (Redis + Lua), holds, OrphanSeatRule, snacks, customer info, lookup, hold expiry,
│                 seat-event stream (SSE)
├── payment       PaymentGateway (VNPay, Mock), IPN, reconciliation
├── ticket        ticket issuing, QR tokens
├── membership    point ledger, VIP evaluation
├── notification  email outbox, templates
├── admin         admin-only controllers, dashboard queries, audit log
├── demo          seed loader, nightly reset
├── chat          (planned)  intent router, tools, FAQ retrieval, LLM gateway, budget
└── kiosk         (planned)  device auth, lookup, printing
```

### 4.2 Layers inside a module

```
<module>/
  api/          @RestController, request/response DTOs, DTO mappers      (HTTP only)
  application/  services = use cases, commands, results, transactions    (business logic)
  domain/       entities, value objects, domain rules (e.g. OrphanSeatRule, PriceCalculator)
  infra/        repositories, native queries, external clients (VNPay, SMTP)
```

- Controllers call application services only.
- Application services own transactions (`@Transactional`) and call other modules only through their **application service interfaces** (`ER-02`).
- Domain rules are plain Java with no Spring dependencies, so they can be unit-tested directly.

### 4.3 Module dependencies (allowed direction)

```mermaid
flowchart TD
    admin --> catalog & cinema & schedule & pricing & booking & membership
    booking --> schedule & cinema & pricing & membership
    payment --> booking
    booking --> ticket & notification
    membership --> notification
    schedule --> catalog & cinema
    demo --> catalog & cinema & schedule & pricing & booking
    chat -.planned.-> catalog & schedule & booking & pricing
    kiosk -.planned.-> booking & ticket
```

`payment` confirms a booking by calling `BookingService.confirmPaid(...)`. Inside that transaction the booking module calls `ticket` (issue tickets), `membership` (earn points) and `notification` (enqueue email). There are no cyclic dependencies.

## 5. Data Model

### 5.1 Entity overview

```mermaid
erDiagram
    CINEMA ||--o{ ROOM : has
    ROOM ||--o{ SEAT : has
    MOVIE ||--o{ MOVIE_TRANSLATION : has
    MOVIE ||--o{ SHOWTIME_TEMPLATE : schedules
    MOVIE ||--o{ SHOWTIME : shown_in
    ROOM ||--o{ SHOWTIME : hosts
    SHOWTIME ||--o{ SOLD_SEAT : sells
    SEAT ||--o{ SOLD_SEAT : sold_as
    BOOKING ||--o{ SOLD_SEAT : owns
    BOOKING ||--o{ BOOKING_SEAT : contains
    BOOKING ||--o{ BOOKING_SNACK : contains
    BOOKING ||--o{ PAYMENT : paid_by
    BOOKING ||--o{ TICKET : issues
    USER ||--o{ BOOKING : makes
    USER ||--o{ POINT_LEDGER : earns
    SHOWTIME ||--o{ BOOKING : for
```

### 5.2 Tables (v1)

Conventions: `BIGSERIAL` ids (bookings use `UUID`), `created_at` / `updated_at timestamptz`, enums as `text` + `CHECK` (`ER-08`).

**Identity**
```
users            id, email UNIQUE, password_hash, full_name, phone,
                 role CHECK (CUSTOMER|STAFF|ADMIN),         -- STAFF unused since D-044 (kept: V1 is frozen)
                 preferred_locale, vip_since, vip_until, is_seed, created_at
                 -- vip_since = current VIP period start (NULL after a lapse); vip_until kept as history (BR-18)
refresh_tokens   id, user_id FK, token_hash UNIQUE, family_id uuid, expires_at,
                 revoked_at, replaced_by_id, created_ip, user_agent, created_at
```

**Cinema**
```
cinemas          id, name, address, phone, timezone,              -- 1 row in v1
                 opening_hours, map_url, is_seed                  -- V10
rooms            id, cinema_id FK, name, cleanup_minutes DEFAULT 15, is_active, is_seed
seats            id, room_id FK, row_label, seat_number, col_index,
                 seat_type CHECK (SINGLE|COUPLE),
                 is_active,                        -- false = blocked (not sellable in future holds)
                 UNIQUE (room_id, row_label, seat_number)
```

**Catalogue**
```
movies               id, slug UNIQUE, original_title, duration_min,
                     age_rating CHECK (P|K|T13|T16|T18), country_code,
                     audio_language, subtitle_language, release_date, release_offset_days,
                     status CHECK (NOW_SHOWING|COMING_SOON|ENDED),
                     poster_url, backdrop_url, trailer_youtube_id, is_seed
movie_translations   movie_id FK, locale, title, synopsis, PK (movie_id, locale)
genres               id, code UNIQUE, is_seed                     -- is_seed: V10
genre_translations   genre_id FK, locale, name, PK (genre_id, locale)
movie_genres         movie_id FK, genre_id FK, sort_order, PK (movie_id, genre_id)   -- sort_order: V10
movie_credits        id, movie_id FK, role CHECK (DIRECTOR|CAST), person_name, sort_order
```

**Schedule**
```
showtime_templates   id, movie_id FK, room_id FK, start_time time,
                     days_of_week smallint,           -- bitmask, bit0 = Monday
                     active, is_seed
showtimes            id, movie_id FK, room_id FK, starts_at, ends_at, blocked_until,
                     status CHECK (SCHEDULED|CANCELLED),
                     source CHECK (TEMPLATE|MANUAL), template_id NULL,
                     UNIQUE (room_id, starts_at),
                     EXCLUDE USING gist (room_id WITH =, tstzrange(starts_at, blocked_until) WITH &&)
                       WHERE (status <> 'CANCELLED')
sold_seats           showtime_id FK, seat_id FK, booking_id uuid FK, sold_at,
                     PRIMARY KEY (showtime_id, seat_id)         -- final anti-double-sale guarantee
```

Holds are **not** stored in PostgreSQL. They live in Redis (§6). A seat of a showtime is *sold* if it has a `sold_seats` row, *held* if Redis has a live hold key, *blocked* if `seats.is_active = false`, and *available* otherwise. Seat A5 at 18:00 and A5 at 21:00 are independent because every key and row includes `showtime_id`.

**Pricing and snacks**
```
pricing_policies     id, effective_from, discount_day_of_week,
                     adult_discount_day, adult_weekday, adult_weekend,
                     student_price, couple_surcharge,
                     points_rate_pct, vip_threshold_points, vip_snack_discount_pct,
                     hold_minutes, created_by
snacks               id, code UNIQUE, price, image_url, is_combo, active, sort_order, is_seed
snack_translations   snack_id FK, locale, name, description, PK (snack_id, locale)
```

**Booking, payment, tickets**
```
bookings         id uuid, code UNIQUE,                 -- 8 chars Crockford base32
                 showtime_id FK, user_id NULL FK,
                 channel CHECK (WEB|CHAT|KIOSK|ADMIN) DEFAULT 'WEB',     -- ER-04
                 access_token_hash, status (see BR-12), hold_expires_at,
                 customer_name, customer_phone, customer_email, locale,
                 ticket_subtotal, snack_subtotal, snack_discount, total,
                 points_earned, created_at, confirmed_at
booking_seats    booking_id FK, seat_id FK, ticket_type CHECK (ADULT|STUDENT|COUPLE),
                 unit_price, PK (booking_id, seat_id)
booking_snacks   booking_id FK, snack_id FK, quantity, unit_price, discount_pct
payments         id, booking_id FK, provider CHECK (VNPAY|MOCK), txn_ref UNIQUE, amount,
                 status CHECK (INITIATED|SUCCEEDED|FAILED|EXPIRED),
                 provider_txn_no, raw_response jsonb, created_at, completed_at
tickets          id, booking_id FK, seat_id FK, ticket_type, admits smallint,
                 qr_token UNIQUE, status CHECK (VALID|CHECKED_IN|VOID),
                 checked_in_at NULL               -- CHECKED_IN / checked_in_at never written (D-044; V1 is frozen)
```

**Membership and operations**
```
point_ledger     id, user_id FK, booking_id NULL FK, points,
                 type CHECK (EARN|REVERSAL|ADJUST), earned_at, expires_at
email_outbox     id, type, payload jsonb, status CHECK (PENDING|SENT|FAILED),
                 attempts, next_attempt_at, last_error
audit_log        id, actor_user_id, action, entity_type, entity_id, changes jsonb, created_at
```

### 5.3 Indexes

`showtimes (movie_id, starts_at)`, `showtimes (room_id, starts_at)`, `sold_seats (booking_id)`, `bookings (user_id, created_at DESC)`, `bookings (status, hold_expires_at)`, `point_ledger (user_id, earned_at)`, `payments (status, created_at)`.

### 5.4 Size estimate

- PostgreSQL: about 175 showtimes in the rolling window (5 rooms × ~5/day × 7 days). With ~25% simulated occupancy, that is roughly 6k `sold_seats` rows. Older rows are purged nightly (`BR-26`).
- Redis: at most a few hundred hold keys at once, plus one sold set and ~10 row-version keys per showtime. Well under 5 MB.

### 5.5 Seed layouts (5 rooms)

| Room | Single rows × seats | Couple row × seats | People |
| --- | --- | --- | --- |
| Room 1 | A–J: 10 × 16 | K: 8 | 176 |
| Room 2 | A–I: 9 × 14 | J: 7 | 140 |
| Room 3 | A–H: 8 × 12 | I: 6 | 108 |
| Room 4 | A–H: 8 × 12 | I: 6 | 108 |
| Room 5 | A–F: 6 × 10 | G: 5 | 70 |

## 6. Concurrency and Consistency (Redis holds + PostgreSQL sales)

### 6.1 Ownership

| Store | Owns | Guarantee |
| --- | --- | --- |
| Redis | **Holds** (TTL = hold duration), row versions, sold mirror, seat events | Atomic Lua scripts; TTL frees seats without any job |
| PostgreSQL | **Sales** (`sold_seats`), bookings, payments, tickets | Primary key `(showtime_id, seat_id)` = final anti-double-sale guarantee |

Invariant: **a seat is held only in Redis and sold only in PostgreSQL.** Losing Redis data loses unpaid holds (bad UX) but never causes a double sale.

All seat-inventory access goes through the `SeatInventory` interface (`booking` module). `RedisSeatInventory` implements it, with the scripts in `src/main/resources/redis/*.lua`. No other code touches the seat keys (`ER-10`).

### 6.2 Redis key schema

All keys of one showtime share the hash tag `{st:<showtimeId>}`, so multi-key Lua scripts stay valid on Redis Cluster.

| Key | Type | TTL | Meaning |
| --- | --- | --- | --- |
| `cb:{st:42}:seat:<seatId>` | string = bookingId | hold TTL | Seat held by the booking |
| `cb:{st:42}:booking:<bookingId>` | set of seatIds | hold TTL | Seats of one hold |
| `cb:{st:42}:rowver:<rowLabel>` | integer | showtime end + 1 day | Row version (optimistic concurrency) |
| `cb:{st:42}:sold` | set of seatIds | showtime end + 1 day | Mirror of `sold_seats` |
| `cb:{st:42}:sold:ready` | string | showtime end + 1 day | Mirror has been loaded |
| `cb:holdowner:<ownerKey>` | string `<showtimeId>:<bookingId>` | hold TTL | One active hold per owner (`BR-10`) |
| channel `cb:seat-events:<showtimeId>` | pub/sub | — | `HELD`, `RELEASED`, `SOLD` events, fanned out to SSE clients (§6.9) |
| `cb:rl:<policy>:<key>` | Bucket4j state | bucket refill time | Rate limits (`ER-14`) |
| `cb:lock:<environment>:<jobName>` | string | `lockAtMostFor` | ShedLock (the Redis provider inserts the environment) |
| `cb:cat:movies:<status>:<genre or ->:<locale>` | JSON string | 60 s | Public movie list; unknown genre codes are not cached |
| `cb:cat:movie:<slug>:<locale>` | JSON string | 60 s | Public movie detail |
| `cb:cat:snacks:<locale>` | JSON string | 60 s | Snack menu at base prices; the VIP discount is applied per request after the cache |
| `cb:cat:cinema` | JSON string | 60 s | Cinema info and rooms |

A Redis failure on a `cb:cat:*` read or write is treated as a cache miss; catalogue reads keep working from PostgreSQL.

`ownerKey` is `u:<userId>` for members and `c:<clientId>` for guests (the `X-Client-Id` header, §7.3).

### 6.3 Lua scripts

| Script | Keys | Atomic behaviour | Returns |
| --- | --- | --- | --- |
| `load_sold.lua` | sold, ready | If ready exists: no-op. Otherwise `SADD` the seat ids read from PG, set ready, `EXPIREAT` both. | `LOADED` / `ALREADY` |
| `snapshot.lua` | sold, rowvers, seat keys | Reads sold flags, holders and row versions in one step | arrays |
| `commit_hold.lua` | rowvers, seat keys, booking set, sold | Row versions must equal the expected ones → `VERSION_CHANGED`. Each seat must not be sold → `SEAT_SOLD`, nor held by another booking → `SEAT_HELD`. Then `SET … PX ttl` for each seat, `SADD` + `PEXPIRE` the booking set, `INCR` the row versions, `PUBLISH HELD`. | `OK` / code + seat ids |
| `release_hold.lua` | booking set, seat keys, rowvers | Delete only the seat keys whose value is this booking, delete the set, `INCR` versions, `PUBLISH RELEASED` | count |
| `extend_hold.lua` | booking set, seat keys | All seats still owned → `PEXPIRE` all to the new TTL; otherwise no change | `OK` / `LOST` |
| `claim_for_sale.lua` | seat keys, sold, booking set | Each seat must be neither sold nor held by another booking. Owned **or free again** seats are (re)set as owned with a 5 min TTL. | `OK` / `TAKEN` + seat ids |
| `mark_sold.lua` | sold, seat keys, booking set, rowvers | `SADD sold`, delete own hold keys and the set, `INCR` versions, `PUBLISH SOLD` | `OK` |
| `publish_expired.lua` | sold, seat keys | For the seats of an expired booking: keep those that are neither sold nor held by anyone (the TTL already freed them), then `PUBLISH RELEASED` for those seats only. Seats re-held by another booking meanwhile are skipped, so clients never see them as free. | seat ids published |

Every `PUBLISH` payload is `{"type":"HELD|RELEASED|SOLD","seatIds":[…]}`. It never contains booking ids or owners (`ER-10b`).

Scripts are loaded once (`EVALSHA`, with a fallback to `EVAL` on `NOSCRIPT`). Every script has an integration test.

### 6.4 Creating a hold (`BookingService.createHold`)

Called when the customer clicks "Book" on the booking page (`BR-09`). The request carries the seats **and** the snack lines.

```
1. Validate (Java): showtime SCHEDULED and not started (BR-24); seats exist in the room and are active;
   counts match seat types and size (BR-05, BR-07); snack lines valid and active (BR-19a).
2. Release the owner's previous hold if any (BR-10).
3. ensureSoldMirrorLoaded(showtimeId): if `sold:ready` is missing, read sold_seats from PG → load_sold.lua.
4. Up to 3 attempts:
     snap = snapshot.lua(rows touched by the request)
     Java: unavailable = sold ∪ held-by-others ∪ inactive seats
           requested seats all available?  OrphanSeatRule passes for each single row? (BR-08)
     r = commit_hold.lua(expected row versions, seatIds, bookingId, ttl = hold_expires_at − now)
     OK → continue;  VERSION_CHANGED → next attempt;  SEAT_SOLD / SEAT_HELD → 409 SEAT_UNAVAILABLE
   Three version conflicts → 409 SEAT_UNAVAILABLE (client refreshes the map).
5. PostgreSQL tx: insert booking HOLDING, booking_seats with price snapshot (BR-04), booking_snacks with the
   VIP discount snapshot (BR-19), hold_expires_at.
   On failure → release_hold.lua (compensation) and rethrow.
6. SET cb:holdowner:<owner> PX ttl.
```

**Why it is correct:** every hold and release in a row increments that row's version, so the row cannot gain a hold between the snapshot and the commit without the commit failing. TTL expiry can only free seats, which never turns a passing selection into an unsafe one. The orphan rule is implemented only in Java (and in TypeScript for UX), never in Lua (`ER-20`). Two customers choosing A3 and A5 in the same row: one commit increments the row version first, the other retries, sees the new hold, and is rejected by the orphan rule.

### 6.5 Payment start and expiry

- **Payment start:** `extend_hold.lua` sets the TTL to `hold_expires_at + 2 min` grace (`BR-11`). `LOST` → `410 HOLD_EXPIRED` and no payment is created. Redis unavailable → `503 SEAT_SERVICE_UNAVAILABLE` (the customer must not pay for seats that may not be protected).
- **Expiry:** Redis TTL frees the seats with no job. A TTL expiry publishes nothing, so `HoldExpiryJob` (every 30 s) moves `HOLDING` bookings past `hold_expires_at`, and `PENDING_PAYMENT` bookings past `hold_expires_at + 2 min`, to `EXPIRED`, then calls `SeatInventory.publishExpired` (`publish_expired.lua`) so open seat maps show the seats as free within about 30 s. Correctness never depends on this event (§6.9).
- **Release:** `DELETE /api/bookings/{id}` → `release_hold.lua` + booking `RELEASED`.

### 6.6 Confirming after payment (`BookingService.confirmPaid`)

```
1. PG tx: SELECT payment FOR UPDATE. Already SUCCEEDED → return the "already confirmed" result (idempotent, BR-13).
2. claim_for_sale.lua(bookingId, seats, ttl = 5 min)
     TAKEN → payment SUCCEEDED, booking NEEDS_ATTENTION, commit, return (BR-14)
     Redis unavailable → skip (see below)
3. INSERT sold_seats …  (primary key violation → roll back to a savepoint, NEEDS_ATTENTION)
   booking CONFIRMED, tickets, points (membership), email outbox (notification); commit.
4. @TransactionalEventListener(AFTER_COMMIT): mark_sold.lua. On failure: log; SoldSetReconcileJob repairs the mirror.
```

Skipping step 2 during a Redis outage is safe. Without Redis nobody can create new holds, so the only possible competitor is another sale, which the primary key rejects.

### 6.7 Seat-map read

`GET /api/showtimes/{id}/seat-map` = room layout (in-memory cache) + sold set (Redis mirror, loaded from PG on miss) + holders (`MGET` of the showtime's seat keys, pipelined). Seats held by the caller's own booking (matching `X-Booking-Token`) are returned as `HELD_BY_YOU`. The response is never cached elsewhere.

### 6.8 Failure modes

| Failure | Effect | Handling |
| --- | --- | --- |
| Redis unavailable | Holds cannot be created; no seat events | Catalogue still works. Seat map returns sold seats from PG plus `inventoryAvailable=false`, and the UI disables "Book". `POST /bookings` → `503 SEAT_SERVICE_UNAVAILABLE`. Open SSE streams receive an `inventory` event with `available=false` (§6.9). Confirmation uses the PG primary key only. |
| Redis restarted without data | Unpaid holds lost; mirror lost | Payment start → `HOLD_EXPIRED`. Mirror reloads from PG (`sold:ready` missing). No double sale. |
| `mark_sold.lua` fails after commit | Mirror misses seats | Hold keys still block the seats for ≤ 5 min. `SoldSetReconcileJob` (every 1 min, upcoming showtimes) compares `SCARD` with the PG count and deletes `sold` + `ready` on mismatch, forcing a reload. The PG primary key backstops any gap. |
| Duplicate / concurrent IPN | — | Payment row lock + `SUCCEEDED` check |
| Admin refund | Seats become sellable again | Delete the `sold_seats` rows, then delete `sold` + `ready` in Redis to force a reload |

Production Redis should enable AOF persistence (`appendonly yes`, `appendfsync everysec`) where the host allows it.

### 6.9 Seat map freshness (Server-Sent Events)

Clients **do not poll**. An open seat map subscribes to `GET /api/showtimes/{id}/seat-events` (`text/event-stream`, public, `ER-10b`, D-047).

```mermaid
sequenceDiagram
    participant B as Browser (seat map)
    participant API as Backend instance
    participant RD as Redis
    B->>API: GET /showtimes/42/seat-events (EventSource)
    API-->>B: event: ready
    B->>API: GET /showtimes/42/seat-map (full snapshot)
    Note over RD: commit_hold / release_hold / mark_sold / publish_expired
    RD-->>API: PUBLISH cb:seat-events:42 {type, seatIds}
    API-->>B: event: seats {type, seatIds}
    Note over B: apply in place; reconnect → reload the full map
```

**Server**
- Each backend instance holds **one** Redis pattern subscription `cb:seat-events:*` (Lettuce pub/sub connection) and fans the messages out to its local `SseEmitter`s, grouped by showtime id. This works with any number of instances because every instance receives every event.
- Event types sent to the browser:

| SSE `event` | `data` | When |
| --- | --- | --- |
| `ready` | `{"showtimeId":42}` | Right after the stream opens; the client then loads the full seat map |
| `seats` | `{"type":"HELD"\|"RELEASED"\|"SOLD","seatIds":[57,58]}` | A hold, release, expiry or sale (Lua `PUBLISH`, §6.3) |
| `inventory` | `{"available":false}` / `{"available":true}` | Redis connection lost / restored (`inventoryAvailable`, §6.8) |
| *(comment)* `: ping` | — | Heartbeat every 15 s, so proxies keep the connection open |

- The stream sends `retry: 3000`. An emitter closes after 30 minutes; the browser reconnects automatically. Streams are capped per client IP (`ER-14`). Heartbeat, timeout and cap are operational settings in `cinebot.sse.*`.
- `HELD` comes from `commit_hold.lua`; `RELEASED` from `release_hold.lua` (customer goes back) and `publish_expired.lua` (hold expiry, §6.5); `SOLD` from `mark_sold.lua`.
- Admin refunds and the nightly demo reset publish no event (they force a sold-mirror reload instead). Open maps show those seats as free after their next reconnect or reload; this rare delay is accepted.
- Payloads never contain booking ids. The browser does not need them: its own hold does not exist yet while it is on the booking page (`BR-09`).

**Client**
- `EventSource` on mount; on every `ready` (first connect **and** each reconnect) it refetches the full seat map, so missed events never leave a stale map. After a `409 SEAT_UNAVAILABLE` it also refetches.
- `seats` events update the cached seat map in place (TanStack Query cache). A selected seat that becomes `HELD`/`SOLD` is deselected with a toast (`DESIGN.md` §6.3).
- The stream closes when the page is hidden for more than 60 s and reopens (with a full reload) when it becomes visible again.

**Proxy requirement:** the reverse proxy in front of `/api` must stream `text/event-stream` without buffering (SSE proxy check, §14). The response sets `Cache-Control: no-cache` and `X-Accel-Buffering: no`.

## 7. Authentication and Authorization

### 7.1 Tokens

| Token | Lifetime | Client storage | Server storage |
| --- | --- | --- | --- |
| Access (JWT HS256, claims `sub`, `role`, `exp`, `jti`) | 15 min | Memory only | None |
| Refresh (opaque, 256-bit) | 7 days | Host-only cookie `HttpOnly; Secure; SameSite=Strict; Path=/api/auth` (no `Domain`, so the public and admin sites keep separate sessions) | SHA-256 hash in `refresh_tokens` |

### 7.2 Refresh rotation with reuse detection

```mermaid
flowchart TD
    R[POST /api/auth/refresh] --> F{token hash found?}
    F -- no --> E401[401]
    F -- yes --> V{revoked or already replaced?}
    V -- "no" --> OK[mark replaced_by new token<br/>issue new access + refresh<br/>same family]
    V -- "yes, within 10s grace" --> SAME[return the existing successor]
    V -- "yes, after grace" --> REVOKE[revoke whole family<br/>401: possible token theft]
```

- Login creates a new family. Logout revokes the family.
- The frontend runs a single-flight refresh (one refresh call shared by concurrent requests) and calls `/refresh` once on application start.
- CSRF: the cookie is scoped to `/api/auth`, and those endpoints require the `X-Requested-With` header plus an allow-listed `Origin` (`APP_PUBLIC_URL`, `ADMIN_PUBLIC_URL`, later `KIOSK_PUBLIC_URL`).
- **Same-site requirement:** each app (`<domain>`, `admin.<domain>`) reaches the API through `/api/*` on its own host (proxied by Caddy, §14), so every request is same-origin for the browser and the cookie stays first-party. Otherwise browsers block the cookie as third-party.

### 7.3 Booking access (guest and member)

`POST /api/bookings` returns a random `bookingToken`. The server stores `access_token_hash`, and every booking-scoped endpoint requires `X-Booking-Token`. Members are additionally authorized by `user_id`. The same mechanism lets the **chat hand a booking to the checkout page** and lets a **kiosk act on a booking** without a user session.

**Client id (guests).** The frontend generates a random UUID once, stores it in `localStorage` and sends it as `X-Client-Id` on `POST /api/bookings`. It identifies the hold owner for `BR-10` (`cb:holdowner:c:<clientId>`). Members use `u:<userId>` instead. The client id is not a security credential; it only scopes "one active hold".

### 7.4 Authorization matrix

| Endpoint group | Public | Booking token | CUSTOMER | ADMIN | KIOSK device (planned) |
| --- | --- | --- | --- | --- | --- |
| Catalogue, showtimes, seat map, seat events (SSE), snacks | ✅ | | | | |
| Booking-scoped calls | | ✅ | ✅ own | ✅ | |
| `/api/me/**` | | | ✅ | | |
| `/api/admin/**` | | | | ✅ | |
| `/api/kiosk/**` | | | | | ✅ |

There is no `/api/staff/**` group any more (D-044). The `STAFF` role value has no permissions. Serving the admin app on its own subdomain hides it from customers but is **not** an access control: the matrix above is enforced for every request (`ER-26`).

## 8. Key Flows and Jobs

### 8.1 Booking and payment

```mermaid
sequenceDiagram
    participant U as Browser
    participant API as Spring Boot
    participant RD as Redis
    participant DB as PostgreSQL
    participant VNP as VNPay Sandbox
    U->>API: GET /showtimes/{id}/seat-events (SSE) + GET seat-map
    Note over U: one page: ticket counts, seats, snacks
    U->>API: POST /bookings (showtimeId, counts, seatIds, snacks) on "Book"
    API->>RD: snapshot rows, then commit_hold (row versions, PUBLISH HELD)
    API->>DB: insert booking HOLDING + seat and snack price snapshot
    API-->>U: bookingId, bookingToken, holdExpiresAt
    U->>API: PUT /bookings/{id}/customer (guest)
    U->>API: POST /bookings/{id}/payments VNPAY + both confirmations (BR-20a)
    API->>RD: extend_hold (+2 min grace)
    API->>DB: payment INITIATED, booking PENDING_PAYMENT
    API-->>U: signed redirect URL (expires at hold expiry)
    U->>VNP: pay with test card
    VNP->>API: IPN (signed)
    API->>RD: claim_for_sale
    API->>DB: confirmPaid tx (sold_seats, CONFIRMED, tickets, points, outbox)
    API->>RD: after commit: mark_sold
    API-->>VNP: RspCode
    VNP-->>U: redirect to /checkout/{id}/result
    U->>API: poll GET /bookings/{id} until final
```

### 8.2 Booking state machine

```mermaid
stateDiagram-v2
    [*] --> HOLDING: customer clicks Book
    HOLDING --> RELEASED: customer goes back to the booking page
    HOLDING --> PENDING_PAYMENT: payment started
    PENDING_PAYMENT --> HOLDING: payment failed
    PENDING_PAYMENT --> CONFIRMED: payment succeeded
    HOLDING --> EXPIRED: hold timeout
    PENDING_PAYMENT --> EXPIRED: timeout plus grace
    EXPIRED --> CONFIRMED: late success, seats free
    EXPIRED --> NEEDS_ATTENTION: late success, seats taken
    CONFIRMED --> REFUNDED: admin only
    NEEDS_ATTENTION --> REFUNDED: admin only
```

### 8.3 Payment gateways

```java
public interface PaymentGateway {
    PaymentProvider provider();                                        // VNPAY, MOCK
    PaymentInitResult initiate(Payment payment, Booking booking, Instant expiresAt);
    CallbackVerification verifyCallback(Map<String, String> params);  // signature + parsing
    Optional<ProviderStatus> query(Payment payment);                  // reconciliation
}
```

- **VNPay:** HMAC-SHA512 checksum, `vnp_Amount = total × 100`, `vnp_ExpireDate = hold expiry`, `vnp_TxnRef = payments.txn_ref`. The IPN is the source of truth; the return URL only verifies and redirects.
- **Mock (Demo Pay):** `initiate` returns `/pay/mock/{paymentId}`. Its page calls `POST /api/payments/mock/{paymentId}`, which runs the same confirmation path as an IPN.
- **`PaymentReconciliationJob` (every 1 min):** queries `INITIATED` VNPay payments older than 1 minute. This covers local development without a public IPN URL, and lost IPNs.

### 8.4 Scheduled jobs

| Job | Schedule (cinema time) | Purpose |
| --- | --- | --- |
| `HoldExpiryJob` | every 30 s | Move expired bookings to `EXPIRED` in PG (Redis TTL already freed the seats) and publish `RELEASED` via `publish_expired.lua` (`BR-11`, §6.9) |
| `SoldSetReconcileJob` | every 1 min | Compare the Redis sold mirror with `sold_seats` for upcoming showtimes; force a reload on mismatch (§6.8) |
| `PaymentReconciliationJob` | every 1 min | Resolve pending VNPay payments |
| `EmailOutboxJob` | every 30 s | Send emails with retry/backoff |
| `RollingShowtimeJob` | 00:05 daily + startup + lazy guard | Keep 7 days of showtimes (`BR-25`) |
| `VipEvaluationJob` | 01:00 daily | Renew or lapse VIP (`BR-18`) |
| `DemoResetJob` | 03:00 daily | Restore seed data, purge old data (`BR-26`) |

The lazy guard is needed because free hosting may sleep at midnight. `CatalogService` checks "has the window been generated for today?" on the first request of a day and triggers generation if not. All jobs use **ShedLock with the Redis provider**, so they run once even with several instances.

## 9. API

### 9.1 Endpoint catalogue

**Public**
```
GET  /api/movies?status=&genre=
GET  /api/movies/{slug}
GET  /api/movies/{slug}/showtimes?from=&days=
GET  /api/showtimes/{id}
GET  /api/showtimes/{id}/seat-map
GET  /api/showtimes/{id}/seat-events      text/event-stream (§6.9)
GET  /api/snacks
GET  /api/cinema
```

**Booking** (booking token or owner)
```
POST   /api/bookings                      seats + snack lines in one request (BR-09)
GET    /api/bookings/{id}
PUT    /api/bookings/{id}/snacks          replace snacks while HOLDING (not used by the web v1 flow; kept for chat)
PUT    /api/bookings/{id}/customer
DELETE /api/bookings/{id}
POST   /api/bookings/{id}/payments
GET    /api/bookings/{id}/tickets
POST   /api/bookings/lookup
```

**Payments**
```
GET  /api/payments/vnpay/ipn
GET  /api/payments/vnpay/return
POST /api/payments/mock/{paymentId}
```

**Auth and account**
```
POST /api/auth/register | login | refresh | logout
GET|PUT /api/me
GET  /api/me/bookings
GET  /api/me/membership
```

**Admin**
```
/api/admin/dashboard | movies | rooms | showtimes | showtime-templates
/api/admin/pricing | snacks | bookings | audit-log
```

### 9.2 Error codes (`ER-05`)

| HTTP | Code | When |
| --- | --- | --- |
| 400 | `VALIDATION_FAILED` | Bean Validation errors (with field details) |
| 401 | `UNAUTHENTICATED`, `TOKEN_REUSED` | Missing or expired token; refresh token reuse |
| 401 | `INVALID_CREDENTIALS` | Wrong email or password |
| 403 | `FORBIDDEN`, `BOOKING_TOKEN_INVALID` | Wrong role; wrong or missing booking token |
| 404 | `NOT_FOUND` | |
| 409 | `EMAIL_TAKEN` | Registration with an existing email |
| 409 | `SEAT_UNAVAILABLE` | Seats taken (response lists the seat ids) |
| 409 | `SHOWTIME_OVERLAP` | Admin creates an overlapping showtime |
| 409 | `INVALID_STATE` | Action not allowed in the current booking state |
| 409 | `RESOURCE_IN_USE` | Deleting a movie with showtimes or a snack used by bookings; changing a room layout with future holds or sales |
| 410 | `HOLD_EXPIRED` | Booking hold has expired |
| 422 | `ORPHAN_SEAT` | `BR-08` violated (response lists the orphan seat ids) |
| 422 | `TICKET_COUNT_MISMATCH`, `BOOKING_TOO_LARGE`, `SALES_CLOSED`, `NOT_BOOKABLE` | `BR-05`, `BR-07`, `BR-24`, `BR-23` |
| 422 | `CUSTOMER_INFO_REQUIRED` | Guest starts a payment before entering contact details (`BR-20`) |
| 422 | `SEED_PROTECTED` | Deleting seed data (`BR-26`) |
| 429 | `RATE_LIMITED` | |
| 500 | `INTERNAL_ERROR` | Unexpected error (details only in logs) |
| 503 | `SEAT_SERVICE_UNAVAILABLE` | Redis unavailable; holds cannot be created or extended (§6.8) |

The complete, authoritative list of endpoints, schemas and codes is `docs/api/openapi.yaml`.

### 9.3 Localisation

The `Accept-Language` header (`vi`/`en`) selects translations, with a fallback to `vi`. Emails use `bookings.locale`. Error codes are translated on the client.

## 10. Extension Points for Planned Modules

v1 deliberately includes the following hooks so the chatbot and the kiosk can be added **without changing existing tables or breaking existing APIs**:

| Hook in v1 | Used by |
| --- | --- |
| Channel-agnostic application services (`ER-01`) | Chat tools, kiosk endpoints |
| `bookings.channel` | Chat (`CHAT`), kiosk walk-up sales (`KIOSK`) |
| Booking token (§7.3) | Chat → checkout handoff, kiosk acting on a booking |
| `SeatInventory` interface (Redis) | Chat `get_seat_map` / `suggest_seats`, kiosk walk-up sales |
| SSE seat stream `/api/showtimes/{id}/seat-events` (v1, fed by Redis pub/sub) | Live seat map inside the chat widget and the kiosk, multi-instance |
| One frontend app per subdomain (`ER-26`, §11.1) | Kiosk app on `kiosk.<domain>` |
| Redis already deployed (rate limits, caches) | Chat answer cache, LLM budget counters, chat session memory, kiosk lookup rate limits |
| Error codes instead of messages (`ER-05`) | Chat phrases errors conversationally; kiosk shows short messages |
| `tickets.qr_token`, `admits` | Kiosk lookup by QR, one printed ticket per seat |
| Presentational booking components (`ER-17`) | Chat widgets, kiosk screens |
| `OrphanSeatRule` as a pure domain class | Seat suggestion algorithm |

### 10.1 Chatbot module (planned)

```mermaid
flowchart LR
    W[Chat widget<br/>React] -- "POST /api/chat/messages (SSE reply)" --> C[ChatController]
    C --> G[Guardrails<br/>rate limit, budget, scope]
    G --> R{IntentRouter}
    R -- "button / keyword / regex" --> RB[Rule handlers]
    R -- "FAQ-like" --> CA[Answer cache] --> FQ[FAQ retrieval<br/>pgvector] --> SM[Small model]
    R -- "complex" --> LLM[LLM with tool calling]
    RB & SM & LLM --> T[ChatToolRegistry]
    T --> S[Existing services:<br/>Catalog, Schedule, Booking, Pricing]
    S --> W2[Structured reply:<br/>text + widgets]
```

**New tables (future migration):**
```
chat_sessions      id uuid, user_id NULL, locale, created_at, last_active_at, ip_hash
chat_messages      id, session_id FK, role (USER|ASSISTANT|TOOL), content, widgets jsonb,
                   intent, engine (RULE|CACHE|FAQ|LLM), tokens_in, tokens_out, cost_micros, created_at
faq_entries        id, code, active, is_seed  + faq_translations (faq_id, locale, question, answer)
faq_embeddings     faq_id, locale, embedding vector(…)        -- pgvector extension
llm_usage_daily    date, tokens_in, tokens_out, cost_micros    -- reporting (live counters in Redis)
```

**New Redis keys (future):** `cb:chat:cache:<locale>:<hash(normalized question)>` (answer cache, TTL 24 h), `cb:chat:budget:<yyyy-mm-dd>` (cost counter, `INCRBY`, checked before each LLM call), `cb:chat:session:<id>` (recent turns + summary, TTL 2 h), `cb:chat:rl:<ip|user>` (Bucket4j).

**Tools exposed to the LLM.** Each tool is a thin adapter over an existing application service:

| Tool | Service call |
| --- | --- |
| `search_movies(genre, status, date, timeOfDay, ageMax)` | `CatalogService.search` |
| `get_movie(slug)` | `CatalogService.getDetail` |
| `list_showtimes(movie, date, timeOfDay)` | `ScheduleService.listShowtimes` |
| `get_seat_map(showtimeId)` | `BookingQueryService.seatMap` |
| `suggest_seats(showtimeId, adult, student, couple)` | `SeatSuggestionService.suggest` (new; uses `OrphanSeatRule`) |
| `quote_price(showtimeId, counts)` | `PriceCalculator` |
| `search_faq(query)` | `FaqService.search` |
| `lookup_booking(code, emailOrPhone)` | `BookingService.lookup` |

Holds and payment are **not** LLM tools. They are triggered by widget buttons that call the normal booking API (`BR-C-02`). The chat reply format is `{ text, widgets: [{type: "movie_cards" | "showtimes" | "ticket_counter" | "seat_map" | "snack_picker" | "checkout_link", data}] }`. The widget renders these with the v1 presentational components.

**LLM gateway.** `LlmClient` interface (provider-agnostic), with the system prompt in resources, prompt caching, `max_tokens` limits, and the last N turns plus a summary as context.

### 10.2 Kiosk module (planned)

Staff check-in was dropped (D-044); the kiosk only looks up bookings and prints tickets.

**New tables (future migration):**
```
kiosk_devices    id, name, token_hash UNIQUE, active, last_seen_at, created_by
ticket_events    id, ticket_id FK, type (PRINTED|REPRINTED|VOIDED),
                 actor_type (KIOSK|ADMIN), actor_id, reason, created_at
```

**Endpoints:**
```
POST /api/kiosk/lookup                      {code | qrToken, phoneLast4}   (device token)
POST /api/kiosk/bookings/{code}/print       -> printable ticket data, logs PRINTED/REPRINTED
```

**Frontend:** a separate kiosk app served on `kiosk.<domain>` (§11.1): full-screen layout, no navigation. It reuses `features/booking` and `features/checkout` ticket components (`DESIGN.md` §11).

## 11. Frontend Architecture

```
src/
  apps/
    public/          index.html, main.tsx, router.tsx, PublicLayout      → <domain>
    admin/           index.html, main.tsx, router.tsx, AdminLayout       → admin.<domain>
    kiosk/           (planned) index.html, main.tsx, router.tsx          → kiosk.<domain>
  app/               shared providers (QueryClient, i18n, auth), ProtectedRoute
  pages/             route components (thin: compose features, read params); pages/admin/* only imported by apps/admin
  features/          movies, showtimes, booking, checkout, auth, membership, admin/*; later chat, kiosk
  components/ui/     shadcn components (from the prototype)
  components/layout/ Nav, Footer, LanguageSwitcher, AdminSidebar
  lib/               api client (axios + refresh interceptor + booking-token header), seat-event stream, money, dates, errors→i18n
  i18n/              locales/{vi,en}/<namespace>.json   (common, errors, catalog, booking, checkout, account, admin…)
  mocks/             MSW handlers per feature (built from the contract)
  styles/            theme.css (design tokens), fonts.css, tailwind.css
```

### 11.1 One app per subdomain (`ER-26`, D-048)

| App | Host | Routes | Contains |
| --- | --- | --- | --- |
| Public | `<domain>` (and `www.`) | `DESIGN.md` §7.1 public tree | Catalogue, booking, checkout, account. **No** admin or kiosk routes, imports, translations or links. |
| Admin | `admin.<domain>` | `/login`, `/`, `/movies`, … (no `/admin` prefix) | Admin pages only; customer pages are not included. |
| Kiosk (planned) | `kiosk.<domain>` | `/`, … | Kiosk screens only. |

- **Build:** one Vite project and one `vite.config.ts`. The app is chosen by mode: `vite --mode admin`, `vite build --mode admin`. Each mode uses `src/apps/<app>/` as root and writes `dist/<app>/`. Scripts: `dev` / `build` (all apps), `dev:admin`, `build:public`, `build:admin`. Local dev servers: public `:5173`, admin `:5174`, both proxying `/api` to `:8080`.
- **Isolation check:** CI fails if `dist/public/**` contains an admin marker (the admin route paths or the `admin-*` i18n namespaces). The same check applies to the kiosk app later.
- **Sessions:** each app has its own host-only refresh cookie (§7.1), so an admin login never logs a customer in on the public site, and vice versa.
- **Admin hardening (not security, only hygiene):** `robots.txt` `Disallow: /`, `<meta name="robots" content="noindex">`, and no link from the public app. The demo admin URL is published only in the README.
- **Hosting:** the reverse proxy on the VPS serves each app's `dist/<app>` on its own host and proxies that host's `/api/*` to the backend (§14).

### 11.2 Client conventions

- **API client:** attaches `Authorization`, `Accept-Language`, `X-Booking-Token` (when the URL is booking-scoped), `X-Client-Id` (persistent UUID from `localStorage`) and `X-Requested-With`. On 401 it performs one shared refresh and retries once.
- **Types:** generated from `docs/api/openapi.yaml` with `openapi-typescript` into `src/lib/api/schema.d.ts`. Hand-written API types are not allowed.
- **Mocks:** MSW handlers per feature (`src/mocks/handlers/<feature>.ts`) built from the contract examples, so frontend work can proceed before the backend endpoint exists.
- **Booking store (Zustand, persisted in `sessionStorage`):** `showtimeId`, counts, selected seats, snack lines, `bookingId`, `bookingToken`, `holdExpiresAt`. It survives reloads and language switches (`FR-I18N-03`), and restores the selection when the customer goes back from checkout (`BR-10`).
- **Seat events:** `lib/seatEvents.ts` wraps `EventSource` for `/api/showtimes/{id}/seat-events` and patches the seat-map query cache (§6.9). Components stay presentational (`ER-17`).
- **Code splitting:** admin and kiosk are separate builds (§11.1); inside the public app the chat widget (later) and heavy pages are lazy-loaded.

## 12. Configuration

| Variable | Purpose |
| --- | --- |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | PostgreSQL |
| `REDIS_URL` | Redis (`redis://localhost:6379` locally, `redis://redis:6379` inside the VPS Compose network) |
| `JWT_SECRET` | HS256 key (≥ 256 bits) |
| `APP_PUBLIC_URL`, `API_PUBLIC_URL` | Redirect and return URLs, CORS / `Origin` allow-list |
| `ADMIN_PUBLIC_URL`, *(planned)* `KIOSK_PUBLIC_URL` | Admin and kiosk app origins (`Origin` allow-list, §7.2) |
| `VNPAY_TMN_CODE`, `VNPAY_HASH_SECRET`, `VNPAY_PAY_URL`, `VNPAY_QUERY_URL` | Sandbox credentials |
| `PAYMENT_PROVIDERS_ENABLED` | e.g. `VNPAY,MOCK` |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM` | SMTP |
| `CINEMA_TIMEZONE` | Default `Asia/Ho_Chi_Minh` |
| `DEMO_MODE` | Enables seed protection, nightly reset, simulated occupancy |
| *(planned)* `LLM_PROVIDER`, `LLM_API_KEY`, `CHAT_DAILY_BUDGET_USD` | Chatbot |

Business values (prices, hold minutes, VIP threshold…) live in `pricing_policies`, not in environment variables, so admin can change them (`[Config]` in `RULES.md`).

Profiles: `local` (Docker Compose PostgreSQL + Redis, Mock payment by default), `test` (Testcontainers PostgreSQL + Redis), `demo`, `prod`. The committed `local` profile is a second document inside `application.yml`; `application-local.yml` stays git-ignored for personal overrides. Rate-limit capacities are operational settings in `cinebot.rate-limits.*` (D-031), not business values. SSE settings live in `cinebot.sse.*` (heartbeat 15 s, emitter timeout 30 min, max streams per IP; D-047).

## 13. Testing Strategy

| Level | Scope |
| --- | --- |
| Domain unit tests | `OrphanSeatRule` (shared fixture `orphan-rule-cases.json`, `ER-20`), `PriceCalculator`, VIP evaluation, VNPay signing |
| Redis integration (Testcontainers `redis:7`) | Every Lua script; concurrent holds (20 threads, 1 winner); neighbouring-seat race (A3/A5); version-conflict retry; TTL expiry frees seats; release deletes only own keys; sold-mirror load and reconcile; `publish_expired` skips re-held seats |
| Seat events | Hold, release, expiry and sale each reach an SSE client of the same showtime (and not of another one); payloads contain no booking ids; Redis down → `inventory` event; per-IP stream cap |
| Cross-store integration (Testcontainers PG + Redis) | Duplicate IPN; late IPN (both branches); Redis stopped → `503` on hold, confirmation still correct via PG primary key; `mark_sold` failure repaired by the reconcile job |
| Other integration | Overlap constraint, rolling generator idempotency, refresh-token reuse |
| Web layer (MockMvc) | Auth rules, booking token, admin role, error code mapping |
| Frontend (Vitest) | Orphan rule with the same fixture, price display, booking store, API error mapping, seat-event handling (reload on `ready`, in-place updates, deselect on conflict) |
| Build | `dist/public` contains no admin code (§11.1) |
| E2E (optional, Playwright) | Guest booking with Demo Pay; member checkout skips step 1; seat booked in one browser appears held in another |

## 14. Deployment

Everything runs on **one self-hosted VPS** (D-050) with Docker Compose. Only email and the payment sandbox are external.

```mermaid
flowchart LR
    B[Browser] --> C
    B2[Admin browser] --> C
    subgraph VPS [VPS – Docker Compose]
        C[Caddy :443<br/>domain → dist/public<br/>admin.domain → dist/admin<br/>/api/* → backend]
        C -- "/api/* (streams SSE)" --> A[Backend container<br/>JRE 21, :8080 internal]
        A --> P[(PostgreSQL 16<br/>volume, internal only)]
        A --> R[(Redis 7<br/>AOF, noeviction, internal only)]
    end
    A --> M[SMTP Brevo / Resend]
    A <--> N[VNPay sandbox]
```

- **Reverse proxy: Caddy** (proposed). It obtains and renews the TLS certificates for `<domain>` and `admin.<domain>`, serves each app's static files with SPA fallback to `index.html`, and proxies `/api/*` of both hosts to the backend, so every API call is same-origin (§7.2). Caddy streams `text/event-stream` without extra settings. If nginx is used instead it needs `proxy_buffering off` (or the `X-Accel-Buffering: no` header the backend already sends), `proxy_http_version 1.1` and a `proxy_read_timeout` longer than the 15 s heartbeat.
- **Only the proxy is public.** The firewall opens 22 (SSH, key-only), 80 and 443. The backend, PostgreSQL and Redis listen on the Compose network only and are never published on a host port. `REDIS_URL` is plain `redis://redis:6379` inside that network.
- The backend is built as a Docker image (multi-stage Maven → JRE 21) and checked with `/actuator/health` (Compose healthcheck, restart `unless-stopped`).
- **Persistence and backups.** PostgreSQL and Redis data live in named volumes; Redis runs with `--appendonly yes --maxmemory-policy noeviction`. A nightly `pg_dump` (after the 03:00 demo reset) is kept for 7 days and copied off the VPS. Seed content is restored by the reset anyway (`BR-26`), so a lost database costs at most the members' accounts and the last 7 days of bookings.
- **Secrets** live in a `.env` file on the VPS (mode 600, never committed, `ER-13`), listing the variables of §12.
- The VPS does not sleep, so scheduled jobs run on time; the lazy guard (§8.4) stays as a safety net after downtime.
- VNPay sandbox IPN URL: `https://<domain>/api/payments/vnpay/ipn`.
- One custom domain with `A` records for `<domain>`, `admin.<domain>` and later `kiosk.<domain>`, all pointing at the VPS. Choosing the domain is open question Q7.
- The proxy must stream `text/event-stream` without buffering or a short timeout (§6.9). The backend streams correctly on its own; the risk is any proxy between the browser and the backend (Caddy/nginx, or a CDN such as Cloudflare in proxied mode). Run the check below before launch; if a CDN in front cannot stream, use DNS-only mode for the API hosts or serve the API on `api.<domain>` (same site, so the cookie stays first-party).
- **SSE proxy check** (run once against the backend directly, then through each app's `/api`, with a real showtime id):
  1. `curl.exe -N -H "Accept: text/event-stream" https://<domain>/api/showtimes/<id>/seat-events` – `event: ready` must print **immediately** and `: ping` about every 15 s. Output arriving in bursts, or only when the connection ends, means the proxy buffers.
  2. Leave it open for 5 minutes. A disconnect at a fixed interval (e.g. every 30 or 60 s) means a proxy timeout; the client recovers by reconnecting and reloading, but the timeout should be raised or bypassed.
  3. Two browsers on the same showtime: holding a seat in one turns it grey in the other within about a second (DevTools → Network → the `seat-events` request → EventStream tab shows each event).
- **Operations we own:** OS security updates, Docker image updates, backups and uptime. An external uptime monitor pings `https://<domain>/actuator/health` via the proxy (only the health endpoint is exposed).

## 15. Architecture Decision Records (summary)

| ADR | Decision | Rationale |
| --- | --- | --- |
| 001 | Modular monolith, package-by-feature | Small team, one deployable unit, clear boundaries for future chat/kiosk |
| 002 | **Redis for holds, PostgreSQL for sales** | Native TTL, atomic Lua scripts, fast seat maps, pub/sub for real-time and multi-instance; PostgreSQL primary key stays the final guarantee (§6) |
| 003 | `sold_seats` table instead of one row per seat per showtime | Only sales need durability; holds are temporary and live in Redis |
| 003a | Optimistic row versions instead of a distributed lock | No lock leases or timeouts; the orphan rule stays in Java only |
| 004 | Hold when the customer clicks "Book" on the one-page booking screen, 10 min (D-045) | Avoids lock spam and last-step seat loss; seats and snacks are saved in one request (`BR-09`) |
| 005 | IPN-only confirmation + reconciliation | Browser redirects are not trustworthy |
| 006 | JWT access + rotating refresh with reuse detection | Stateless API with revocable sessions |
| 007 | Booking token for booking-scoped access | Supports guests, chat handoff and kiosk uniformly |
| 008 | Rolling templates + nightly reset | Demo is always alive and admin features stay real |
| 009 | Error codes, client-side translation | One API for web, chat and kiosk in two languages |
| 010 | Contract-first API (`docs/api/openapi.yaml`), generated TS types, MSW mocks | Frontend and backend (and parallel agents) build against one frozen contract |
| 011 | SSE seat events instead of polling (D-047) | One-way updates fit SSE; Redis pub/sub already exists and works across instances; reload on (re)connect keeps it correct without replay |
| 012 | One frontend build per subdomain (D-048) | Customers cannot discover the admin or kiosk apps from the public bundle; separate sessions per app; server authorization stays the real control |
| 013 | No staff check-in (D-044) | Out of the product scope; V1 schema values for check-in stay unused because applied migrations are never edited |
| 014 | One self-hosted VPS with Docker Compose and Caddy (D-050) | Full control of SSE streaming and timeouts, no sleeping, one bill; costs: we own backups, updates and uptime |
