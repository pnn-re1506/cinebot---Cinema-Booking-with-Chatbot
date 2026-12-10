# CineBot – What Each Wave Delivered

A catch-up report for the owner. One section per wave: what was built, where it lives, how to try it, what was decided and what is still open. Status and the full decision log stay in [`PROGRESS.md`](PROGRESS.md); the build process is in [`AGENT-EXECUTION-PLAN.md`](AGENT-EXECUTION-PLAN.md).

Last updated: 2026-12-10 (Wave 1 complete, gate G1 passed locally; design change D-044…D-048).

---

## How the work is done

- The integrator (the main chat) writes the API contract and shared files, prepares one **task card** per job, and launches worker agents in parallel (**Grok 4.7 high fast** in Waves 0–1, **Grok 4.7 xhigh** from now on, D-051). Each agent may edit only the folders its task owns.
- When a wave finishes, the integrator reviews each task (ownership, tests, contract), merges it into `main`, re-runs every test, fixes small issues in shared files, and updates the docs. That checkpoint is a **gate** (G0, G1, …).
- Every commit is free of the `Co-authored-by: Cursor` trailer (a local `commit-msg` hook strips it).

| Wave | Content | Status |
| --- | --- | --- |
| 0 | Foundation: contract, backend skeleton, frontend skeleton | ✅ Gate G0 passed, pushed, CI green |
| 1 | Domain rules, catalogue, schedule, auth (7 tasks + F2b + D-042 fix) | ✅ Gate G1 passed, pushed, CI green |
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

## Wave 1 – Domain, catalogue, schedule, auth (complete)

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

### B2 · Catalogue, cinema and demo data (backend)
- APIs: movie list (by status and genre) and detail, snack menu, cinema info with rooms. Answers are cached in Redis for 60 seconds; if Redis is down the pages still load from the database. VIP members see the snack discount, which is never stored in the shared cache.
- Room seat layouts generated from a short description per room (standard, VIP and couple rows).
- Demo data (loaded in the `local` and `demo` profiles, safe to load twice): CineBot Lumière with 5 rooms, 14 genres, the **15 approved movies** (D-052: 10 now showing, 5 coming soon one week apart, Vietnamese and English titles and synopses, official trailers, TMDB posters), the **6 snacks** (D-053) and **29 daily showtime slots** that never overlap.
- One small migration (`V10`): cinema opening hours, map link, genre order per movie.

### D-042 fix · Ended movies (backend)
- A movie marked "ended" shows no showtimes any more, and its leftover future showtimes return "not found".

### F2b · Home carousels (frontend)
- Hero: one now-showing movie at a time, with ‹ › arrows, dots and the Left/Right keys; no autoplay; "Watch trailer" appears only when the movie has a trailer.
- Now showing / Coming soon rows scroll sideways a page at a time with ‹ › arrows (swipe on phones); the arrows are disabled at the ends.

### Integrator work at gate G1
- TMDB credit and link in the footer (TMDB supplies the movie images).
- **Bugbot review of the whole wave.** It found two problems, both fixed with tests:
  - a made-up genre in the movie-list address created a new Redis entry each time; unknown genres are no longer cached;
  - the movie page sent the visitor's own date to the server, so a phone with the wrong date saw an error; the server now picks the day.
- The footer's two "See cinema details" links are now read out by screen readers as written (small fix by a worker agent).
- Result on `main`: **backend 579 tests, frontend 155 tests, all green.**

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
| D-052 | The 15 seed movies, their age ratings, release dates and the 29 daily showtime slots are approved |
| D-053 | Snack menu: solo combo 99k, couple combo 129k, popcorn M 59k / L 79k, soft drink L 45k, water 20k |

---

## What you can try today

```powershell
# Frontend on mock data (home, movie detail, cinema page, sign-in)
cd frontend
$env:VITE_USE_MOCKS = "true"; pnpm dev        # http://localhost:5173

# Real backend with the demo data (15 movies, 7 days of showtimes, cinema, snacks, demo accounts).
# PostgreSQL, Redis and the backend run as containers that keep running and restart on their own (D-054).
docker compose up -d                        # Swagger UI: http://localhost:8080/swagger-ui.html
docker compose up -d --build backend        # after backend code changes

# Frontend against the real backend (Vite forwards /api to port 8080)
cd frontend
pnpm dev
```

Seat selection, booking and payment are not built yet (Wave 2–3); the "Book" buttons lead to placeholder pages.

---

## After gate G1

1. Pushed; GitHub Actions green on `5cfe155`.
2. **IX-1** (plan approved, starts when the owner says so) (integrator, before Wave 2): contract v1.1.0 types, split the frontend into public and admin apps, remove the admin links from the public site, `/terms`, security and port changes for Wave 2.

Carried to later waves: D-041 change in `MembershipPolicy` (B8, Wave 3); empty-selection error code (Q13, B5b, Wave 2); same-site cookie setup for deployment (I2).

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
