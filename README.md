# LegacyLoop — Backend

An institution-agnostic alumni and placement platform. Any university, college, bootcamp or training institute configures it for themselves — no code changes. Java 21 · Spring Boot 3.5 · Spring Cloud ·
MySQL 8 · MongoDB 7 · RabbitMQ · Redis · AWS S3 · Google Gemini.

> **Build status: backend complete and deployable, now institution-agnostic (Phase 1).**
> Branding, the student identifier, the academic structure and role vocabulary are all
> configuration. See [`docs/04-institution-agnostic-refactor.md`](docs/04-institution-agnostic-refactor.md)
> for the audit and the Phase 2 multi-tenancy plan. All seven
> services, plus the full Docker Compose stack, GitHub Actions, nginx config, AWS deployment
> guide, Postman collection (59 requests) and demo seed data. Remaining: the React frontend.

---

## Prerequisites

| Tool | Version | Check |
|---|---|---|
| JDK | 21 | `java -version` |
| Maven | 3.9+ | `mvn -v` |
| Docker Desktop | current | `docker compose version` |

On Windows, run the commands below from **Git Bash** or **PowerShell** in the repo root.

---

## 1. Configure

```bash
cp .env.example .env
```

Open `.env` and set at minimum:

```
MYSQL_ROOT_PASSWORD=<anything>
MYSQL_PASSWORD=<anything>
MONGO_INITDB_ROOT_PASSWORD=<anything>
MONGO_APP_PASSWORD=<anything>
REDIS_PASSWORD=<anything>
RABBITMQ_PASSWORD=<anything>
JWT_SECRET=<see below>
INTERNAL_API_KEY=<any uuid>
```

Generate a real JWT secret (HS512 needs ≥ 64 bytes):

```bash
openssl rand -base64 64
```

`.env` is gitignored. Never commit it.

---

## 2. Run everything at once (recommended)

```bash
docker compose up -d --build      # 10-15 minutes the first time
docker compose ps                 # wait for all services to report healthy
curl http://localhost:8080/actuator/health
```

That brings up MySQL, MongoDB, Redis, RabbitMQ, Zipkin and all seven Spring Boot services.
Optional extras live behind profiles so the default start stays lean:

```bash
docker compose --profile monitoring up -d    # Prometheus + Grafana
docker compose --profile frontend up -d      # once the frontend repo exists
```

Full deployment instructions — EC2 sizing, nginx, TLS, webhooks, troubleshooting — are in
[`docs/02-aws-deployment-guide.md`](docs/02-aws-deployment-guide.md).

To develop against the services from your IDE instead, start only the infrastructure:

## 2b. Infrastructure only (for IDE development)

```bash
docker compose -f docker-compose.infra.yml up -d
docker compose -f docker-compose.infra.yml ps
```

Wait until all five containers report `healthy` (about 40 seconds — MySQL is the slow one).

| Service | URL / port | Notes |
|---|---|---|
| MySQL | `localhost:3307` | **3307, not 3306** — avoids clashing with a local MySQL install |
| MongoDB | `localhost:27017` | collections + indexes created automatically |
| Redis | `localhost:6379` | password-protected |
| RabbitMQ | http://localhost:15672 | management UI, log in with `RABBITMQ_USER` / `RABBITMQ_PASSWORD` |
| Zipkin | http://localhost:9411 | distributed traces |

Verify the databases were created:

```bash
docker exec -it ll-mysql mysql -ulegacyloop -p -e "SHOW DATABASES;"
# expect legacyloop_auth, legacyloop_core, legacyloop_payment
```

---

## 3. Build

```bash
mvn clean install -DskipTests     # or: mvn clean install   to run the unit tests
```

First run downloads the Spring dependency tree — allow a few minutes.

---

## 4. Run the platform services

Start them **in this order**. Two terminals, or two Boot Dashboard entries in STS.

```bash
# 1 — service registry
mvn -pl eureka-server spring-boot:run

# 2 — centralised configuration (wait for Eureka to be up first)
mvn -pl config-server spring-boot:run

# 3 — auth service
mvn -pl auth-service spring-boot:run

# 4 — core service
mvn -pl core-service spring-boot:run

# 5 — feed service
mvn -pl feed-service spring-boot:run

# 6 — payment service
mvn -pl payment-service spring-boot:run

# 7 — gateway (start last; it needs the others registered)
mvn -pl api-gateway spring-boot:run
```

Short on RAM? Eureka + Config + Gateway + Auth + Core is enough to demo the AI pipeline;
add Feed and Payment only when you need the social or premium flows.

### Smoke test the whole chain

```bash
# register (OTP is printed in the auth-service console when MAIL_ENABLED=false)
curl -X POST http://localhost:8080/api/v1/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"email":"student@example.org","password":"Legacy@2026","fullName":"Test Student",
       "contactNumber":"9876543210","role":"STUDENT","studentIdentifier":"STU-100241","batchId":"2026-A"}'

# verify with the OTP from the console
curl -X POST http://localhost:8080/api/v1/auth/verify-otp \
  -H 'Content-Type: application/json' \
  -d '{"email":"student@example.org","otp":"123456"}'

# log in
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"student@example.org","password":"Legacy@2026"}'

# use the access token
curl http://localhost:8080/api/v1/users/me -H "Authorization: Bearer <accessToken>"
```

### Demo the AI pipeline

```bash
# 1. upload a PDF resume (text-based, not a scan)
curl -X POST http://localhost:8080/api/v1/resumes \
  -H "Authorization: Bearer <token>" -F "file=@resume.pdf" -F "makePrimary=true"

# 2. add a company, then post a job as an alumni account
# 3. apply as the student — returns 201 immediately
curl -X POST http://localhost:8080/api/v1/applications/jobs/1 \
  -H "Authorization: Bearer <token>" -H 'Content-Type: application/json' -d '{}'

# 4. a second or two later, the score is there
curl http://localhost:8080/api/v1/applications/1/analysis -H "Authorization: Bearer <token>"
```

`AI_PROVIDER` picks the engine: `STUB` (default — deterministic keyword overlap, no key, no
internet), `GEMINI` (set `GEMINI_API_KEY`), or `OLLAMA` (set `OLLAMA_BASE_URL`). If the chosen
provider fails at runtime, core-service automatically retries with the offline evaluator so the
flow never dead-ends during a demo.

Resumes go to `./uploads` while `STORAGE_LOCAL=true`; flip it to `false` and set the AWS keys
for real S3.

### Payments

Razorpay test-mode webhooks cannot reach `localhost`. During development either run
`ngrok http 8080` and point the Razorpay dashboard webhook at
`https://<ngrok-id>.ngrok.io/api/v1/payments/webhook`, or demo that flow against the deployed
box. `POST /api/v1/payments/verify` gives the browser instant feedback, but premium is granted
by the **verified webhook** — the client is never trusted to declare its own payment successful.

After premium is granted the user must refresh their token (log out and in, or wait for the
15-minute access token to expire) before the `premium` claim appears in the JWT.

Swagger: auth :8081 · core :8082 · feed :8083 · payment :8084 — all at `/swagger-ui.html`

Checks:

- Eureka dashboard → http://localhost:8761 — `CONFIG-SERVER` appears in the instance list
- Config server → http://localhost:8888/application/dev — returns the merged shared config as JSON
- Health → http://localhost:8761/actuator/health and http://localhost:8888/actuator/health

From an IDE, run `EurekaServerApplication` then `ConfigServerApplication` as Java
applications — no extra VM arguments needed.

---

## What you can actually run right now

| Works today | Arrives in |
|---|---|
| MySQL, MongoDB, Redis, RabbitMQ, Zipkin via compose | — |
| `legacyloop-common` library (DTOs, events, error codes, security filters, validators) + its unit tests | — |
| Eureka discovery server on 8761 | — |
| Config Server on 8888 serving `config-repo/` | — |
| API Gateway on 8080 — JWT validation, rate limiting, CORS, circuit breakers | — |
| Auth Service on 8081 — register, OTP, login, refresh rotation, logout, RBAC, admin approval, audit | — |
| Core Service on 8082 — companies, jobs, applications, referrals, profiles, resumes, analytics | — |
| AI pipeline — Tika/PDFBox extraction, Gemini + Ollama + offline evaluator, ATS scoring off RabbitMQ | — |
| Feed Service on 8083 — posts, comments, likes, pinned announcements, chat, live notifications | — |
| Payment Service on 8084 — plans, Razorpay orders, verified webhooks, subscriptions | — |
| React frontend | step 11 |

---

## Layout

```
LegacyLoop-backend/
├── pom.xml                     parent: dependency management, JaCoCo, Lombok + MapStruct processors
├── .env.example                every environment variable, no secrets
├── docker-compose.infra.yml    MySQL, MongoDB, Redis, RabbitMQ, Zipkin
├── docker-compose.yml          full stack: infra + all seven services
├── .github/workflows/          CI (build + test) and CD (deploy to EC2)
├── deploy/nginx/               reverse proxy config for the EC2 host
├── monitoring/                 Prometheus scrape config + Grafana provisioning
├── docs/
│   ├── 00-architecture-and-folder-structure.md
│   ├── 02-aws-deployment-guide.md
│   └── postman/LegacyLoop.postman_collection.json
├── config-repo/                YAML served by the config server
│   ├── application.yml         shared by every service
│   ├── application-dev.yml
│   └── application-prod.yml
├── legacyloop-common/          shared jar — NOT a service
│   └── com/legacyloop/common/{constant,dto,enums,event,exception,filter,security,validation}
├── eureka-server/              service registry           :8761
├── config-server/              centralised configuration  :8888
├── api-gateway/                single entry point         :8080
├── auth-service/               identity, tokens, RBAC     :8081
├── core-service/               jobs, applications, AI     :8082
├── feed-service/               posts, chat, WebSocket     :8083
├── payment-service/            plans, Razorpay, premium   :8084
└── scripts/
    ├── sql/00-create-databases.sql
    └── mongo/01-init.js
```

---

## Postman

Import `docs/postman/LegacyLoop.postman_collection.json`. 59 requests across 12 folders. The
login requests store the tokens in collection variables automatically, so nothing needs
pasting by hand.

Several requests deliberately assert failures — illegal status transitions, duplicate
applications, forged identity headers — because those are the ones an evaluator asks about.

## Demo data

Register your users through the API first (passwords must be BCrypt hashed by the
application), then:

```bash
docker exec -i ll-mysql mysql -ulegacyloop -p legacyloop_core \
  < scripts/sql/seed-demo-data.sql

docker exec -i ll-mongodb mongosh legacyloop_feed \
  -u legacyloop -p '<MONGO_APP_PASSWORD>' --authenticationDatabase legacyloop_feed \
  < scripts/mongo/03-seed-demo-posts.js
```

Never live-register users during a presentation.

## Configuring it for your institution

Nothing below requires a rebuild.

**At first start**, set these in `.env` — they seed the institution row and nothing more:

```
INSTITUTION_NAME=Riverside Institute of Technology
INSTITUTION_SHORT_NAME=Riverside
INSTITUTION_LOGO_URL=https://…/logo.svg
INSTITUTION_THEME_COLOR=#1F3BB3

# What YOU call your student identifier, and the format it must match
STUDENT_IDENTIFIER_LABEL=Roll Number
STUDENT_IDENTIFIER_REGEX=^\d{8}$
STUDENT_IDENTIFIER_HINT=8 digits

# What YOU call the staff role
STAFF_ROLE_LABEL=Career Services
```

**Afterwards**, an administrator edits all of it in the UI — branding, identifier rules,
vocabulary and feature switches — through `PUT /api/v1/institution/branding` and
`PUT /api/v1/institution/settings`. The environment values are first-run defaults only.

**Academic structure** (departments, programs, branches, batches) is created in-app via
`/api/v1/institution/*`. There is no hardcoded course or batch list anywhere; batch labels
are free text, so `2025-A`, `Spring 2026` and `Batch Alpha` are all equally valid.

The client reads `GET /api/v1/institution/public-config` at boot and builds its validation
from it — which is what keeps the identifier rule from drifting between the API and the form.

## Roles

| Authority (code, JWT, `@PreAuthorize`) | Default label | Rename it to |
|---|---|---|
| `ROLE_STUDENT` | Student | Learner, Trainee, Participant |
| `ROLE_ALUMNI` | Alumni | Graduate, Former Student |
| `ROLE_INSTITUTION_STAFF` | Institution Staff | Placement Head, Career Officer, Training Coordinator |
| `ROLE_PLATFORM_ADMIN` | Platform Admin | — |

Authority is code; the label is data. The legacy names `ROLE_PLACEMENT_HEAD` and `ROLE_ADMIN`
still resolve, so tokens and clients from before the rename keep working.

## Conventions this codebase enforces

- **Every response** is an `ApiResponse<T>` envelope with a stable error code
  (`LL-AUTH-001`, `LL-CORE-014`, …) defined in `ErrorCode`. The frontend switches on the
  code, never on the message text.
- **Constructor injection only** — `private final` + `@RequiredArgsConstructor`. No
  `@Autowired` fields anywhere.
- **Schema changes go through Flyway/Mongock only.** `ddl-auto` is `validate`, so a
  service refuses to start if entity and migration disagree.
- **Every RabbitMQ consumer is idempotent** — events carry an `eventId` and consumers
  record what they have processed, so a redelivery is a no-op.
- **Correlation ids** — `CorrelationIdFilter` puts one in the MDC, so every log line
  across every service can be traced back to a single browser request.
- **`spring-boot-starter-web` is optional in `legacyloop-common`** on purpose: the gateway
  is a WebFlux app and would fail to start if Spring MVC leaked onto its classpath.

---

## Troubleshooting

**Port 3306 / 3307 already in use** — change `MYSQL_EXTERNAL_PORT` in `.env`.

**MySQL container is healthy but the databases are missing** — the init script only runs on
a *first* start. Reset with `docker compose -f docker-compose.infra.yml down -v` (this
deletes the volumes) and start again.

**Config server returns `{}`** — it cannot find `config-repo`. Run it from the repo root, or
set `SPRING_CLOUD_CONFIG_SERVER_NATIVE_SEARCH_LOCATIONS` to an absolute path.

**Login returns 403 ACCOUNT_PENDING_APPROVAL** — that is correct for an alumni account. Approve
it as institution staff or the platform admin: `POST /api/v1/admin/users/{id}/approve`. Students skip approval.

**No admin exists** — set `ADMIN_EMAIL` and `ADMIN_PASSWORD` in `.env` and restart auth-service;
`AdminBootstrapRunner` creates it on startup. There is deliberately no password hash committed
to the migrations.

**`CONFIG-SERVER` not in the Eureka dashboard** — Eureka must be running before the config
server starts; registration takes up to 30 seconds.
