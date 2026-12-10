# CineBot – Cinema Booking with Chatbot

Portfolio demo of a single cinema (5 rooms): browse movies, pick tickets, seats (live seat map over Server-Sent Events) and snacks on one page, pay (VNPay sandbox or Demo Pay), earn points and VIP status, plus an admin site on its own subdomain (`admin.<domain>`). A booking chatbot and a ticket-printing kiosk are planned for later.

**Stack:** Java 21 + Spring Boot 3.5, PostgreSQL 16, Redis 7 (seat holds) · Vite + React 18 + TypeScript, Tailwind v4, shadcn/ui.

> Work in progress – see [`docs/PROGRESS.md`](docs/PROGRESS.md).

## Run locally (Windows / PowerShell)

Requirements: JDK 21, Docker Desktop, Node.js 22, pnpm 12.

```powershell
docker compose up -d                       # PostgreSQL 16 + Redis 7 + backend image, http://localhost:8080

cd frontend
pnpm install
pnpm dev                                   # http://localhost:5173, proxies /api to :8080
```

The three containers restart on their own (`unless-stopped`) and keep their data in named volumes. On first start the backend (profile `local`) applies the Flyway migrations and loads the demo seed: cinema, 5 rooms, 15 movies, snacks, showtime templates and demo accounts (password `Demo1234`); it then generates 7 days of showtimes.

| Task | Command |
| --- | --- |
| Rebuild and restart the backend after code changes | `docker compose up -d --build backend` |
| Backend logs | `docker compose logs -f backend` |
| Stop everything (data kept) | `docker compose down` |
| Wipe the data and start from the seed again | `docker compose down -v` |
| Run the backend from source instead (hot reload, debugger) | `docker compose stop backend`, then `cd backend; .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"` |

If another PostgreSQL already listens on port 5432 (for example a Windows service), put `POSTGRES_PORT=5433` in a root `.env` file (git-ignored, read by Docker Compose). The backend container is not affected; only a backend run from source needs `$env:DB_URL = "jdbc:postgresql://localhost:5433/cinebot"`.

The admin app is still served under `/admin` of the dev server; integrator task IX-1 moves it to its own build and dev server (`pnpm dev:admin`, http://localhost:5174), matching `admin.<domain>` in production (`docs/ARCHITECTURE.md` §11.1).

Details: [`backend/README.md`](backend/README.md), [`frontend/README.md`](frontend/README.md).

## Checks

```powershell
cd backend;  .\mvnw.cmd -B verify
cd frontend; pnpm lint; pnpm typecheck; pnpm test --run; pnpm build
```

## Documentation

| File | Content |
| --- | --- |
| [`docs/PRD.md`](docs/PRD.md) | What is being built |
| [`docs/RULES.md`](docs/RULES.md) | Business (`BR-*`) and engineering (`ER-*`) rules |
| [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) | Modules, schema, Redis seat holds, API |
| [`docs/DESIGN.md`](docs/DESIGN.md) | Design system and screens |
| [`docs/TERMS.md`](docs/TERMS.md) | Terms page text (VI/EN) |
| [`docs/api/openapi.yaml`](docs/api/openapi.yaml) | API contract |
| [`docs/AGENT-EXECUTION-PLAN.md`](docs/AGENT-EXECUTION-PLAN.md) | Parallel build plan |
| [`docs/PROGRESS.md`](docs/PROGRESS.md) | Status, decisions, open questions |
| [`docs/WAVE-SUMMARY.md`](docs/WAVE-SUMMARY.md) | What each build wave delivered (catch-up report) |
