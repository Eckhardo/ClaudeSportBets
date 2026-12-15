---
name: production-readiness-check
description: Audit this Spring Boot / MySQL project for production readiness and produce a prioritized go/no-go report (blockers, warnings, passed checks). Use whenever the user asks if the app is ready for production, wants a pre-release or pre-deploy check, a go-live checklist, a hardening review, or asks "what's missing before we ship / deploy / go live", even if they never say "production readiness". Also use for questions on actuator exposure, secrets in config, show-sql, ddl-auto, connection pool sizing, logging, or deployment artifacts (Dockerfile, CI) as a whole-project concern.
argument-hint: "[optional focus: security | config | db | observability | build | tests]"
allowed-tools: Read, Grep, Glob, Bash
---

# Production Readiness Check

Goal: tell the user whether this application can safely go live, and if not, exactly what stands in the way. The value is a short, honest, evidence-backed verdict, not a long generic checklist. Every finding must cite a file (and line where possible) or a command result. If you cannot verify something, say "unverified" rather than guessing.

Stack facts that shape the checks (from `.claude/CLAUDE.md`): Java 25, Spring Boot 4.1.1, Maven, MySQL `bulitipper2`, base package `org.ebi.sportbets`, context path `/bulitipper/api`, Lombok, custom `ErrorResponse` (kept deliberately, do not recommend `ProblemDetail`).

Read-only by default: do not edit files or start services unless the user asks. Running `./mvnw` is fine.

## How to run

1. If an argument names a focus area, run only that section; otherwise run all.
2. Gather evidence first (read `pom.xml`, `src/main/resources/application*.properties`, `.gitignore`, `GlobalExceptionHandler`, `config/`, controllers), then run the build commands in section 6.
3. Classify each finding, then write the report in the format at the bottom.

Severity, so the verdict is consistent:
- **BLOCKER**: would cause data loss, a security breach, an outage, or leaks secrets/internals if deployed as-is.
- **WARNING**: works, but a real operational or maintenance risk; fix soon.
- **INFO**: nice to have.

## 1. Security

Why: this app has only `spring-security-crypto` (PasswordEncoder), by design, so there is no framework safety net. Anything not checked explicitly is open.
- **Authentication/authorization**: without the full security starter, every endpoint is anonymous unless the code enforces otherwise. Grep controllers/services for how identity is established (login in `AuthService`, tokens, session, headers). If protected endpoints (admin, per-community data) rely on a client-supplied id with no server-side check, that is a BLOCKER for any internet-facing deployment; say so plainly, and note it is acceptable only for a trusted internal network.
- **Passwords**: stored hashed via `PasswordEncoder` (not plain text, not a weak encoder); `Tipper.passwort` and `passwortHint` never appear in a DTO or log line.
- **Secrets**: no credentials committed. `application-local.properties` must be git-ignored (verify with `git check-ignore -v` and `git ls-files`); check git history is not needed unless the user asks. Production must get DB credentials from environment variables or a secret store, never from `application-local.properties`.
- **Profile default**: `spring.profiles.default=local` means a deployment with no profile silently runs with the local profile and local credentials. Flag it; recommend setting `SPRING_PROFILES_ACTIVE` explicitly and a `prod` profile.
- **Error responses**: `GlobalExceptionHandler`'s catch-all `Exception` handler must return a generic message, not `e.getMessage()` or stack traces; `DataIntegrityViolationException` handler must not leak SQL or constraint names. Read the handler and check what it puts in `ErrorResponse`.
- **Input validation**: request DTOs use `@Valid` + Bean Validation constraints at controller boundaries; no unbounded list/string inputs.
- **CORS / HTTPS**: check for CORS config; TLS is normally terminated at a proxy, so note it as something the deployer must confirm, not a code defect.
- **Dependencies**: run `./mvnw dependency:tree` sanity check and note pinned versions outside the Boot BOM (e.g. `swagger-annotations-jakarta` has an explicit version). OWASP/`dependency-check` is not configured unless the pom says so; report as WARNING if absent.

## 2. Configuration

- `spring.jpa.show-sql=true` is for development: it floods logs and costs performance. WARNING in production; recommend off or a dev-only profile.
- `spring.jpa.hibernate.ddl-auto` must be `none` or `validate` in production. `none` is correct here because the legacy schema is fixed; confirm no profile overrides it with `update`/`create`.
- Hikari: `maximum-pool-size=20`, `minimum-idle=5`, `connection-timeout=30000` exist. Check they fit the MySQL `max_connections` times the number of app instances, and that `max-lifetime` is below MySQL `wait_timeout` (otherwise stale-connection errors); mention if unset.
- `spring.jpa.open-in-view=false` should stay false (it is); confirm no code relies on lazy loading outside transactions. Cross-reference the `check-transactions` and `find-n-plus-one` skills rather than redoing that analysis.
- `serverTimezone=UTC` in the JDBC URL: fine; confirm `LocalDateTime` fields (`anpfiffDate`, `startDate`) are interpreted consistently, since kick-off times are user-facing and `LocalDateTime` carries no zone. WARNING if the business needs multiple time zones.
- Graceful shutdown: `server.shutdown=graceful` and `spring.lifecycle.timeout-per-shutdown-phase` are not set by default; recommend them.
- Dev-only pieces: `spring-boot-devtools` is `optional` + `runtime`, and the Boot plugin excludes it from the repackaged jar by default; verify the packaged jar does not contain it if you build one.
- The compiler/surefire config in the pom contains a Mockito `-javaagent` argLine that depends on the local Maven repository path; confirm CI/build machines can resolve `${settings.localRepository}`.

## 3. Database

- Schema is legacy and not managed by the app (`ddl-auto=none`, no Flyway/Liquibase in the pom). WARNING: no migration tooling means schema changes are manual; recommend documenting or adopting Flyway.
- The `db/` folder: look at it for DDL and check that entity mappings (column names, uniques such as `Team.name`, `Tipper.username`, `TippModus` per-community unique name) match the schema. Do not rewrite it; just flag mismatches you can see.
- Indexes: `Tipp` (by `fk_comm_memb_id`, `fk_spiel_id`, `fk_tipp_modus_id`) and `Spiel` (by `fk_spieltag_id`) are the hot paths; check the DDL for indexes on these foreign keys. `Tipp.tippModus` and `TippConfig.tippModus` have no FK constraint by design, so orphaned references are possible: confirm the service layer validates `TippModus` existence (per `.claude/rules/entities.md`).
- Backups and a restore test are an operational requirement the code cannot prove; list as "unverified, confirm with ops".
- Cascades: Community delete removes memberships, Tipps, TippConfigs and TippModi. Confirm delete endpoints for Community/Competition require a privileged caller, since one request removes a whole subtree.

## 4. Observability and operations

- `spring-boot-starter-actuator` is on the classpath but no `management.*` properties exist. With defaults, only `health` is exposed over HTTP, which is safe but gives no metrics. For production, decide deliberately: expose `health,info,metrics` (and `prometheus` if used), enable `management.endpoint.health.probes.enabled=true` for Kubernetes liveness/readiness, and never expose `env`, `heapdump`, `threaddump`, `beans` or `*` publicly. Check that nothing sets `management.endpoints.web.exposure.include=*`.
- Logging: no `System.out.println`/`printStackTrace` (CLAUDE.md rule; grep `src/main`). Log level for `org.hibernate.SQL` and root should be INFO in production. No passwords, hints or tokens in log statements. Recommend structured logging with request correlation (MDC) as INFO.
- Health check endpoint must be reachable at `/bulitipper/api/actuator/health` because of the context path; make sure load balancer config uses that path.

## 5. Build, packaging, delivery

- Check for a `Dockerfile`, CI pipeline (`.github/workflows`, etc.), and a documented run/deploy procedure in `README.md`. If none exist, report as WARNING (no repeatable build means no repeatable release), and say what the minimum is: `./mvnw clean verify` in CI plus a runnable jar (`spring-boot-maven-plugin` is already configured) and a Java 25 runtime image.
- Version is `0.0.1-SNAPSHOT`; a release must use a non-SNAPSHOT version. WARNING.
- Project metadata in the pom (`licenses`, `developers`, `scm` are empty placeholders): INFO.
- API docs: only `swagger-annotations-jakarta` is present, no springdoc UI; confirm nothing exposes an API explorer unintentionally.

## 6. Verification commands

Run these and report real results, not assumptions:

```
./mvnw clean compile          # compile check (CLAUDE.md)
./mvnw test                   # unit + WebMvc tests
./mvnw clean verify           # includes any integration tests, if configured
git status --short            # uncommitted work
git ls-files | grep -iE "application-.*\.properties|\.env|\.pem|\.key"   # committed secrets
```

Notes: integration tests use profile `it` with `application-it.properties` (git-ignored) and H2, so a fresh checkout or CI machine may lack that file and fail integration tests; flag that as WARNING if tests depend on a git-ignored file. If a command fails, include the failing output summary; a red build is a BLOCKER. If the database is not running, say which checks were skipped for that reason.

Test health: count tests per layer under `src/test` and note which services/controllers have no matching `[ClassName]Test` (naming rule in `.claude/rules/testing.md`). Missing tests on the betting-evaluation logic (`Tipp.winPoints`, TippModus scoring) are worth highlighting because wrong points are a user-visible failure.

## Report format

Use exactly this structure so reports are comparable between runs:

```
# Production Readiness Report: ClaudeSportBets
Date: <today>   Commit: <short sha>   Verdict: GO | GO WITH CONDITIONS | NO-GO

## Blockers (must fix before go-live)
1. <title>: <evidence: file:line or command output>. Fix: <one concrete action>.

## Warnings (fix soon)
1. ...

## Info
- ...

## Passed
- <check>: <evidence>

## Unverified (needs a human or the running environment)
- ...
```

Verdict rule: any blocker means NO-GO; no blockers but warnings that affect security, data or availability means GO WITH CONDITIONS (list the conditions); otherwise GO. Keep each finding to two or three lines, order by severity then by effort (cheap fixes first), and finish with the three most valuable next actions. If the user said the deployment target is an internal/trusted network, downgrade the authentication finding to WARNING and state the assumption in the report.
