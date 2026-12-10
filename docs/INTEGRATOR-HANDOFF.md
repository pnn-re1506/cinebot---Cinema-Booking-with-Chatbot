# Integrator Handoff

Read this first when you take over as **integrator** in a new chat. It holds the working memory that is not in the other docs: the owner's preferences, the current state, the per-wave routine and the pitfalls already hit. Product and engineering facts live in the docs listed in §3; this file only points to them.

Last updated: 2026-12-10 (Wave 1 in progress; design change D-044…D-048 documented).

## 1. Role and owner preferences

- You are the **integrator** (`AGENT-EXECUTION-PLAN.md` §2): you own the contract and shared files, write task prompts, launch worker agents, review, merge, run gates and update `PROGRESS.md`. Workers implement task cards.
- The owner writes in **Vietnamese**. Answer in Vietnamese; keep all docs and code in **English**.
- The owner decides product values. Never invent business values; ask (prefer the `AskQuestion` tool with options, recommended option first).
- **No Cursor contributor in git history.** Commits must not contain `Co-authored-by: Cursor <cursoragent@cursor.com>`. A local hook (`.git/hooks/commit-msg`, shared by all worktrees) strips it. Never use `git commit --no-verify`. After each merge, check: `git log --format="%(trailers)" origin/main..main | Select-String cursoragent` must be empty.
- Ask before pushing to GitHub, rewriting history or deleting things the owner did not approve. The owner approved: merging at gates, removing merged worktrees/branches, pushing `main` after a gate.

## 2. Current state

| Item | Value |
| --- | --- |
| Gate | **G0 passed** (2026-11-11). **G1 open:** Wave 1 is 6/7 merged (B2 missing) |
| `main` | `3782493`, equal to `origin/main` (github.com/pnn-re1506/cinebot---Cinema-Booking-with-Chatbot); tag `contract-v1.0.0`. The 2026-12-10 design docs are uncommitted |
| Backend | Skeleton + B1 (domain rules, pricing), B3 (schedule), B4 (auth); 564 tests locally |
| Frontend | Skeleton + F1 (booking domain), F2 (catalogue pages), F3 (auth); 139 tests locally |
| CI | `.github/workflows/backend.yml`, `frontend.yml` run only when `backend/**`, `frontend/**` or `docs/api/**` change. The Wave 1 code was pushed together with a docs-only head commit, so **CI has not run on the Wave 1 code yet**; the next push touching those paths runs it (or trigger it manually) |

**Abandoned design commit.** `88b4ec0` (2026-11-18, "switch seat map to SSE and self-host media on S3", its own D-044/D-045) was pushed, then `main` was reset to `3782493` on 2026-12-07 and the remote followed. It is no longer on any branch. The 2026-12-10 decisions D-044…D-049 are a new design and do **not** include its S3 media storage; ask the owner before reviving any part of it.

**Wave 1:** B1, B3, B4, F1, F2, F3 merged into `main` and pushed; G1 still needs B2, the D-042 fix, F2b, a Bugbot review and CI green. Q10–Q12 are resolved (D-040…D-042); Q13 (empty-selection error code) is for B5b. **Follow-ups before G1:** implement D-042 in the schedule module (hide future showtimes of `ENDED` movies; small integrator fix or a focused fix task owning `BE/schedule/**`). **For B8:** change `MembershipPolicy.confirm` per D-041. **F2b** (home hero + poster-row carousels, D-043, owns `frontend/src/pages/HomePage.tsx` and `frontend/src/features/movies/**`) runs in parallel with B2. **B2 waits** for the owner to approve the 15 seed movies the integrator drafts (D-035: 10 now showing + 5 coming soon, real films, verified official YouTube trailers, TMDB poster URLs). Cinema values are fixed (D-034). After F1 merges, the integrator adds the TMDB attribution to the footer.

**D-031** rate-limit values were proposed by the integrator; the owner may change them.

**Design change 2026-12-10 (D-044…D-048), docs and contract v1.1.0 already updated; code not yet:** staff check-in dropped; one-page booking with the hold on "Book" (seats + snacks in `POST /api/bookings`); checkout confirmations (`ageConfirmed`, `termsAccepted`) + `/terms`; SSE seat events instead of polling; admin (later kiosk) on its own subdomain as a separate build with no public link. **Before launching Wave 2, run IX-1** (`AGENT-EXECUTION-PLAN.md` §5): regenerate `schema.d.ts`, tag `contract-v1.1.0`, split the frontend into `apps/public` and `apps/admin` (F3's `/admin` guard, `routes.test.tsx`, Footer admin link), `SecurityConfig` (drop `/api/staff/**`, public seat-events, admin origin), new ports `SeatEventSource` and `SeatInventory.publishExpired` with fallbacks. Terms text for F5: `TERMS.md` (D-049).

## 3. Sources of truth (read in this order)

1. `.cursor/rules/project-core.mdc` (always applied) and the other `.cursor/rules/*.mdc`
2. `docs/PROGRESS.md` – status, decision log (D-001…D-049), open questions (Q2…Q13), changelog
3. `docs/AGENT-EXECUTION-PLAN.md` – §1 mechanics, §3 waves, §4 ownership and Flyway ranges, §5 task cards, §6 prompt template and checks, §7 gates, §8 port catalogue, §9 skills per task
4. `docs/RULES.md`, `docs/ARCHITECTURE.md`, `docs/DESIGN.md`, `docs/PRD.md`, `docs/api/openapi.yaml`, `shared/fixtures/*.json`

## 4. Per-wave routine (what actually worked in Wave 0)

1. **Commit everything first.** Worktrees are created from committed `HEAD`.
2. **Launch** all tasks of the wave in **one message**, one call each: `CallDynamicTool` → namespace `cursor`, tool `Task`, arguments `description`, `prompt`, `subagent_type: "best-of-n-runner"`, `model: "grok-4.7-high-fast"`, `run_in_background: true`. Do not poll; a notification arrives when each finishes. Tell the owner briefly what is running.
3. **Prompt** = §6.1 template, fully self-contained (workers have no chat context). Structure used in Wave 0:
   - role + task id; "Repository: your current git worktree (own branch from main at <sha>)";
   - environment: Windows/PowerShell, Docker Desktop running, JDK 21, Node 22, pnpm 12.4.2 (`minimumReleaseAge` 7 days);
   - READ FIRST with exact sections; SKILLS from §9.1 (`.cursor/skills/<name>/SKILL.md`);
   - OWNED PATHS (and explicit "do NOT touch" list);
   - numbered DELIVERABLES with every concrete name, value and test case (copy from the card, add the decisions already made);
   - HARD CONSTRAINTS, WORKFLOW (plan → implement with tests → verification commands → self-review §6.3 → Conventional Commits);
   - FINAL REPORT format (Summary, Branch and worktree path, Files changed, Tests, Deviations, Questions, Suggested doc updates).
4. **Review each branch** when it reports:
   - `git worktree list` (a runner may work in the main folder, which is then checked out on its branch – do not switch or rewrite while it runs);
   - ownership: `git diff --name-only main <branch>` filtered against the owned paths – must be empty outside them;
   - trailers: `git log --format="%h %s%n%(trailers)" main..<branch>`;
   - read the key files; re-run the verification commands yourself (`AGENT-EXECUTION-PLAN.md` §1.3) in that worktree.
5. **Merge** in the wave order: `git checkout main; git merge --no-ff <branch> -m "merge: <ID> <title>"`. Re-run both verification suites on `main`.
6. **Bugbot review** on the wave diff (`review-bugbot` skill); **security review** at G2 and G3. (Skipped at G0: skeleton only.)
7. **Docs:** add the wave's section to `docs/WAVE-SUMMARY.md` (owner-facing catch-up, plain English); resolve every deviation/question from the reports – update `AGENT-EXECUTION-PLAN.md`, `ARCHITECTURE.md`, etc.; in `PROGRESS.md` tick checklists, set gate status, add D-xxx decisions and Q-xxx questions, add a changelog row. Commit `docs: …`.
8. **Clean up:** `git worktree remove <path>`, `git branch -d agent/<…>`.
9. **Push** `main` (with consent). `gh` is not installed; check CI with the public API:
   `Invoke-RestMethod "https://api.github.com/repos/pnn-re1506/cinebot---Cinema-Booking-with-Chatbot/actions/runs?head_sha=$(git rev-parse main)"` and poll until both runs are `completed` / `success`.
10. **Report** to the owner in Vietnamese (outcome first), then ask for the next decision.

## 5. Pitfalls already met

- **`best-of-n-runner` does not always create a worktree.** In Wave 1 all six agents worked in the main checkout, switching branches and stashing each other's files. From Wave 2: create one worktree per task yourself before launching (`git worktree add ..\cinebot-<id> -b agent/<id>-<slug> main`) and put that absolute path in the prompt ("work only in <path>"). Never touch the main checkout while agents run.

- The Shell auto-review sometimes blocks `git merge`, `git commit`, `git push`, history rewrites or ref deletions. If the action is approved by the owner, retry the identical command with `request_smart_mode_approval: true` and the exact block reason.
- Calling `sh` directly on Windows lacks Git's PATH (`sed: command not found`); test hooks with `git hook run commit-msg -- <file>`.
- CRLF warnings on `docs/*.md` are harmless; `.gitattributes` keeps `mvnw`, `*.sh`, `*.lua` as LF.
- pnpm 12 ignores `package.json` `pnpm.overrides`; overrides and `allowBuilds` live in `frontend/pnpm-workspace.yaml`.
- Backend `local` profile is a second document inside `application.yml` (`application-local.yml` is git-ignored for personal overrides).
- `@Fallback` beans also need `@Component`. The task implementing a port **deletes its fallback file** in `common/fallback/`.
- Later tasks cannot add dependencies (`pom.xml`, `package.json` are integrator-only); a missing library is reported, then added by the integrator.
- openapi-typescript reads the root `redocly.yaml` (`x-openapi-ts.output`); frontend regenerates with `pnpm gen:api`.
- The fixture cross-check script used in W0-1 lived in `%TEMP%\cb-verify\verify-fixtures.mjs` (not in the repo, may be gone).

## 6. Wave 1 at a glance

Seven tasks in parallel (cards in `AGENT-EXECUTION-PLAN.md` §5, skills in §9.1, Flyway ranges in §4): **B1** domain rules + `pricing` module (implements `PricingService`), **B2** catalogue, cinema and seed (implements `CatalogQueryService`, `RoomLayoutService`; needs Q3/Q9; Flyway V10–19), **B3** schedule (implements `ScheduleQueryService`, `ShowtimeOccupancy` in `booking/infra/occupancy`; V20–29), **B4** auth and users (implements `UserQueryService`; V30–39), **F1** frontend domain (orphan rule with the shared fixture, money/date, error mapping, booking store), **F2** frontend catalogue (MSW mocks until B2 lands), **F3** frontend auth (replaces `ProtectedRoute.tsx`, `AccountMenu`, plugs into `authBridge`). Gate **G1** follows.

Full history of the planning conversation: Cursor chat "Cinema booking planning chat" (transcript id `d64738e2-5649-4caf-9a4a-e92616b7ae3a`). Search it only for details missing here.
