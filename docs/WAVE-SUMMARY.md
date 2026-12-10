# CineBot – What Each Wave Delivered

A catch-up report for the owner. One section per wave: what was built, where it lives, how to try it, what was decided and what is still open. Status and the full decision log stay in [`PROGRESS.md`](PROGRESS.md); the build process is in [`AGENT-EXECUTION-PLAN.md`](AGENT-EXECUTION-PLAN.md).

Last updated: 2026-12-10 (after Wave 1, 6 of 7 tasks; design change D-044…D-048).

---

## How the work is done

- The integrator (the main chat) writes the API contract and shared files, prepares one **task card** per job, and launches worker agents in parallel (**Grok 4.7 high fast** in Waves 0–1, **Grok 4.7 xhigh** from now on, D-051). Each agent may edit only the folders its task owns.
- When a wave finishes, the integrator reviews each task (ownership, tests, contract), merges it into `main`, re-runs every test, fixes small issues in shared files, and updates the docs. That checkpoint is a **gate** (G0, G1, …).
- Every commit is free of the `Co-authored-by: Cursor` trailer (a local `commit-msg` hook strips it).

| Wave | Content | Status |
| --- | --- | --- |
| 0 | Foundation: contract, backend skeleton, frontend skeleton | ✅ Gate G0 passed, pushed, CI green |
| 1 | Domain rules, catalogue, schedule, auth (7 tasks) | 🟨 6/7 merged and pushed, CI green; B2 (catalogue + seed) waits for the movie list |
| 2–5 | Booking core, payment/tickets/membership, admin, release | ⬜ |

---

## Wave 0 – Foundation (gate G0 passed)

### W0-1 · API contract and shared test data (integrator)
- **`docs/api/openapi.yaml`** (OpenAPI 3.1, v1.0.0, tag `contract-v1.0.0`): every v1 endpoint – public catalogue, showtimes and seat map, bookings, payments (VNPay + Demo Pay), auth, account, admin – with schemas, examples and stable error codes. Frontend types are generated from it, so backend and frontend cannot drift.
- **`shared/fixtures/`**: three JSON files run by both the Java and the TypeScript tests:
  - `orphan-rule-cases.json` – 30 seat-map cases for the "no single empty seat" rule (BR-08);
  - `pricing-cases.json` – day types, ticket prices, booking totals, VIP snack rounding, ticket assignment;
  - `membership-cases.json` – 10 step-by-step points/VIP scenarios (earn, refund, renew, lapse).
- Rules were clarified while writing it (membership dates, snack limits, password policy, phone pattern, new error codes) – D-027…D-030.

### W0-2 · Backend skeleton
- Spring Boot **3.5.16**, Java 21, Maven wrapper; `docker-compose.yml` with PostgreSQL 16 and Redis 7.
- **Full database schema** in one migration (`V1__schema.sql`): all v1 tables, the "no overlapping showtimes in a room" constraint, `sold_seats` (the final guarantee against double sales), and the initial price policy (Tue 45k / weekday 55k / weekend 65k, student 45k, couple +10k, 5% points, VIP at 50,000 points, VIP snack −15%, 10-minute hold).
- Common layer: error responses with stable codes (`ProblemDetail`), security matrix (public / member / admin), JWT, rate limiter and job locks on Redis, Lua-script loader, time zone `Asia/Ho_Chi_Minh` with `+07:00` timestamps, booking-code generator.
- **Ports**: the interfaces modules use to talk to each other, each with a temporary "fallback" so the app always starts while parts are missing.
- Testcontainers test base (real PostgreSQL + Redis in Docker), CI workflow `backend.yml`.

### W0-3 · Frontend skeleton
- Figma prototype turned into a real app: TypeScript (strict), unused libraries removed, prototype kept in `frontend/prototype/` as a visual reference.
- Every route of the site map exists (public pages and admin), loaded lazily.
- API client that adds the language, client id, booking token and auth headers, and refreshes an expired login once for all waiting requests.
- Vietnamese/English text files per feature (a test fails if a key exists in only one language), MSW mock server, design tokens with contrast fixes, Vietnamese-capable fonts (Barlow Condensed, Be Vietnam Pro, JetBrains Mono). CI workflow `frontend.yml`.

### Gate G0
- Both skeletons merged; backend 20 tests and frontend 31 tests green locally and on GitHub Actions.
- Decisions: rate limits (D-031, proposed), Spring Boot 3.5 / pnpm 12 (D-032), schema details (D-033).

---

## Wave 1 – Domain, catalogue, schedule, auth (6 of 7 merged)

Before launch the integrator adjusted shared pieces so the parallel tasks would not block each other: the catalogue port gained "find movie by slug" and "movie display info" (D-036), fallback tests were split per port, `templates.json` moved to B2 and `lib/dates.ts` to F2.

### B1 · Business rules (backend, pure Java)
- No-orphan-seat rule, seat/ticket counting (couple seat = 1 unit, 2 people, max 8 units), ticket-type assignment.
- Day-type and price calculation, VIP snack discount rounded down to 1,000 VND, snack limits (1–10 per line, max 20 lines).
- Points and VIP policy (12-month window, renewal, lapse).
- `PricingService` reads the price policy from the database.
- **482 tests**, all **75 shared fixture cases** pass.

### B3 · Schedule (backend)
- Rolling 7-day schedule generated from templates every night at 00:05, at startup and on the first request of a day; overlapping showtimes are skipped, never crash the job.
- Simulated walk-in sales (15–35% of seats per showtime, never leaving a single empty seat).
- APIs: showtimes of a movie by day (`/api/movies/{slug}/showtimes`) and showtime detail with prices (`/api/showtimes/{id}`), including seats left and "almost full / sold out / sales closed".
- 61 tests.

### B4 · Accounts and login (backend)
- Register, login, logout; 15-minute access token; refresh cookie that rotates on every use, with reuse detection (a stolen old token revokes the whole session family) and a 10-second grace for double clicks.
- `GET/PUT /api/me`; login/register rate limits; no passwords or tokens in logs.
- Demo accounts (password `Demo1234`): `member@cinebot.demo`, `vip@cinebot.demo`, `admin@cinebot.demo`.
- 22 tests.

### F1 · Booking helpers (frontend)
- TypeScript version of the no-orphan rule (same 30 fixture cases), seat/ticket counting, VND formatting, snack discount display, error-code → message mapping, hold countdown hook, booking draft store kept in `sessionStorage` (sends the booking token only for that booking).
- 72 tests.

### F2 · Catalogue screens (frontend, on mock data)
- Home: hero, Now showing / Coming soon tabs, genre chips, movie cards with hover/keyboard info.
- Movie detail: info, synopsis, trailer (loads only on click), 7-day date strip, showtimes grouped by room with availability states.
- Our cinema: CineBot Lumière, demo address/hotline/hours, 5 rooms with capacities.
- 21 tests.

### F3 · Login screens (frontend, on mock data)
- Sign-in / register dialog with validation, account menu, session restored on page load, access token kept only in memory.
- `/account` requires login; `/admin/*` requires the ADMIN role; admin login page shows the demo credentials.
- 15 tests.

### Integrator work at the Wave 1 merge
- The agent runner put all six agents in the same folder; the integrator sorted the work into one commit per task by ownership (no code lost, no conflicts).
- Fixes: translated dialog close label and a React ref warning, removed a test-only workaround from F2's pages, allowed browser CORS pre-checks on the login endpoints.
- Result on `main`: **backend 564 tests, frontend 139 tests, all green.**

### Decisions taken in Wave 1
| ID | Decision |
| --- | --- |
| D-034 | Cinema: **CineBot Lumière**, `123 Đường Demo, Quận 1, TP.HCM`, `028 0000 0000`, `08:30 – 24:00` |
| D-035 | Seed movies: real films with official YouTube trailers and TMDB poster links (with TMDB credit) – **now 10 now showing + 5 coming soon** |
| D-037 | The simulated walk-in sale may exceed the 8-seat customer limit |
| D-038 | Refresh-token rotation design (grace retry without storing raw tokens) |
| D-039 | Phone number is required at registration (as in the contract) |
| D-040 | Ticket price = policy in force at the **showtime start** |
| D-041 | Buying in the VIP gap renews from the old expiry date |
| D-042 | Leftover showtimes of an ended movie are hidden from customers |
| D-043 | Home page gets a hero carousel and a horizontal poster row, both with ‹ › arrows |

---

## What you can try today

```powershell
# Frontend on mock data (home, movie detail, cinema page, sign-in)
cd frontend
$env:VITE_USE_MOCKS = "true"; pnpm dev        # http://localhost:5173

# Backend (auth and /api/me work; showtimes appear once B2 seeds movies and rooms)
docker compose up -d
cd backend
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"   # Swagger UI: http://localhost:8080/swagger-ui.html
```

Until B2 is merged the real backend has no movies or rooms, so the catalogue pages only show data in mock mode.

---

## Still open before gate G1

1. **Movie list** (10 now showing + 5 coming soon) – drafted by the integrator, approved by the owner.
2. **B2** – catalogue APIs, cinema, rooms and seat layouts, snacks, seed data, `templates.json`.
3. **D-042 fix** – hide future showtimes of ended movies (schedule module).
4. **F2b** – home hero and poster-row carousels with arrows (D-043), in parallel with B2.
5. Bugbot review of the wave, push to GitHub, CI green.

Carried to later waves: D-041 change in `MembershipPolicy` (B8, Wave 3); empty-selection error code (Q13, B5b, Wave 2); TMDB credit in the footer (after B2).

---

## Design change – 2026-12-10 (docs only, before Wave 2)

The owner changed five things. All docs and the API contract (now **v1.1.0**) were updated; the code follows in the next waves.

| Change | What it means | Where the code lands |
| --- | --- | --- |
| Staff check-in dropped (D-044) | No ticket scanning at the door; tickets are checked by hand. The kiosk (look up + print) is still planned. | IX-1 removes the unused staff API group |
| One booking page (D-045) | Ticket types, seat map and snacks on one page, like Cinestar. Seats are held when the customer clicks **Đặt vé**, together with the snacks. The 10-minute countdown starts at checkout. | B5b, F4 (Wave 2) |
| Checkout confirmations (D-046) | Two required boxes (age rating, terms) and a new Terms page; the summary card follows the reference screenshot. | B6, F5 (Wave 3); Terms text in `TERMS.md` (D-049) |
| Live seat map via SSE (D-047) | Seats taken by others appear instantly; the browser no longer asks every 5 seconds. | B5a, B5b, F4 (Wave 2) |
| Admin on its own subdomain (D-048) | Admin site at `admin.<domain>`, built separately, not linked from the public site. Login still protects it. | IX-1 (before Wave 2), F7/F8, I2 |
