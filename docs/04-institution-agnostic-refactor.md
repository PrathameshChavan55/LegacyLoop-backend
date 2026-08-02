# Making LegacyLoop institution-agnostic — audit, architecture and staged plan

**Scope:** convert a CDAC-specific application into a platform any institution can adopt
without touching source code.

---

## Read this first: the sequencing problem

Your demo is tomorrow. Splitting this request by risk matters more than doing it in order.

| | What it changes | Risk to tomorrow's demo | When |
|---|---|---|---|
| **Phase 1 — De-branding & configuration** | Institution config, configurable student identifier, generic Department/Program/Batch, role rename, neutral seed data, docs | **Low.** Additive; existing data keeps working | **Now** |
| **Phase 2 — True multi-tenancy** | `institution_id` on every table, tenant resolution filter, every query scoped, unique constraints re-keyed, JWT tenant claim | **High.** Touches all 25 tables, every repository, every migration. A missed query leaks one institution's data into another's dashboard | **After the demo** |

Phase 1 alone makes the application *look and behave* institution-agnostic: a new institute
edits configuration, not code. Phase 2 makes one deployment serve *several* institutions
simultaneously. They are separate problems, and conflating them is what makes this dangerous.

**A single-tenant deployment per institution is a legitimate architecture** — it is how most
campus placement products actually ship. If an evaluator asks "can another college use this?"
the honest answer after Phase 1 is: *yes, they deploy their own instance and fill in their
configuration.* That is a complete answer. Phase 2 answers a different question — "can one
deployment serve fifty colleges at once?" — which nobody has asked you.

---

# Step 1 — Audit: every institution-specific implementation

Scanned across 346 backend and 56 frontend files. Grouped by severity.

## 1.1 Hardcoded branding strings

| Location | Content | Kind |
|---|---|---|
| `frontend/src/components/layout/AppShell.tsx` | Footer: "Centre for Development of Advanced Computing, Navi Mumbai" | UI copy |
| `frontend/src/features/auth/AuthLayout.tsx` | Sidebar: "Centre for Development of Advanced Computing · Navi Mumbai" | UI copy |
| `frontend/index.html` | `<title>` and meta description reference CDAC context | Metadata |
| `frontend/src/features/auth/*` | Placeholder emails `you@cdac.in`, `student@cdac.in` | Form placeholders |
| `backend/auth-service/.../OpenApiConfig.java` | `Contact().name("Project Team 34, CDAC")` | API docs |
| `backend/.env.example` | `MAIL_FROM=noreply@legacyloop.in`, `ADMIN_EMAIL=admin@legacyloop.in` | Config default |
| `docs/00-architecture-and-folder-structure.md`, `docs/02-aws-deployment-guide.md`, both READMEs | CDAC references throughout | Documentation |
| `docs/postman/LegacyLoop.postman_collection.json` | Collection description names CDAC; `@cdac.in` variables | API docs |

## 1.2 Student identifier — PRN assumed platform-wide

This is the deepest coupling. PRN is not a universal concept; most institutions use
enrollment, registration, roll or admission numbers, with different formats.

| Location | Content |
|---|---|
| `legacyloop-common/.../validation/ValidPrn.java` | Annotation named for one institution's scheme |
| `legacyloop-common/.../validation/ValidPrnValidator.java` | Regex `^\d{12}$` — CDAC's exact format |
| `auth-service/.../entity/User.java` | Column `prn VARCHAR(12)` |
| `auth-service/.../RegisterRequest.java` | Field `prn`, `@ValidPrn` |
| `auth-service/.../AuthServiceImpl.java` | `existsByPrn`, error `PRN_ALREADY_REGISTERED` |
| `common/.../ErrorCode.java` | `LL-AUTH-014 "This PRN is already registered."` |
| `core-service/.../entity/StudentProfile.java` | Column `prn VARCHAR(12)` |
| `core-service/V1__init_core_schema.sql` | `prn VARCHAR(12)` |
| `auth-service/V1__init_auth_schema.sql` | `prn VARCHAR(12)`, `idx_users_prn` |
| `frontend/validation/schemas.ts` | `const PRN = /^\d{12}$/`, message "PRN is 12 digits" |
| `frontend/RegisterPage.tsx` | Label "PRN", placeholder `260240320116` |
| Postman collection, seed SQL | Real CDAC PRNs as sample values |

## 1.3 Batch and programme — hardcoded to one institution's catalogue

| Location | Content |
|---|---|
| `frontend/RegisterPage.tsx` | `<option value="DAC-2026">PG-DAC 2026</option>`, DBDA, DESD — a hardcoded `<select>` |
| `auth-service/User.java`, `core-service/StudentProfile.java` | `batch_id VARCHAR(40)` free-text, no batch entity |
| `scripts/sql/seed-demo-data.sql` | Batches `DAC-2026`, `DBDA-2026`; education "PG-DAC, CDAC Mumbai, 2026" |
| `scripts/mongo/03-seed-demo-posts.js` | "Eligible batches DAC / DBDA / DESD" |
| `core-service/StudentProfile.java` | `education` is a free-text TEXT column — no Department/Program/Branch model at all |

**There is no Department, Program, Branch, Course, Semester or Batch entity anywhere in the
system.** Everything is a string. This is the largest structural gap.

## 1.4 Role naming assumes a placement cell

| Location | Content |
|---|---|
| `common/.../enums/Role.java` | `ROLE_PLACEMENT_HEAD("Placement Head")`, `ROLE_ADMIN("Admin")` |
| Every `@PreAuthorize` across core, feed, payment, auth | `hasAnyRole('PLACEMENT_HEAD','ADMIN')` — 20+ sites |
| `auth-service/V2__seed_roles_permissions.sql` | Role rows and descriptions |
| `frontend/AppShell.tsx` | `roleLabel` map: "Placement cell" |
| `frontend/features/placement/*` | Directory name, route `/placement`, copy "Placement cell announcement" |
| `common/ErrorCode.java` | `LL-FEED-004 "Only a placement head can pin announcements."` |
| `core-service/PostServiceImpl.java` | Comment and logic naming |

An institution that calls this team "Career Services" or "Training Office" currently cannot
rename it without a code change.

## 1.5 Demo and seed data

| Location | Content |
|---|---|
| `scripts/sql/seed-demo-data.sql` | Real companies (Microsoft, TCS, Infosys, Zoho, Persistent), real CDAC PRNs, CDAC batches, "PG-DAC, CDAC Mumbai" |
| `scripts/mongo/03-seed-demo-posts.js` | "Placement cell: TCS digital drive", CDAC batch names |
| Postman collection | `student@cdac.in`, PRN `260240320116`, "Microsoft" |

Using real company names in shipped seed data is also a trademark question, separate from the
genericisation one.

## 1.6 Configuration gaps

There is no institution configuration at all. These are currently unconfigurable:
institution name, logo, address, contact email, phone, website, theme colour, academic year,
student identifier label, student identifier format, staff role display name, supported
programmes, supported batches.

## 1.7 Lower severity (naming only, no behaviour)

- Package root `com.legacyloop` and product name — this is your **product** name, not an
  institution name. Keep it. A generic platform still has a brand.
- `LL-` error code prefix — product-scoped, fine.
- `legacyloop_auth` / `_core` / `_payment` database names — product-scoped, fine.

---

# Step 2 — Why each of these must be generalised

**Branding in source is a deployment blocker.** An institution that must edit `.tsx` files
and rebuild to change a footer cannot adopt the product — they would be forking it, and every
upgrade becomes a merge conflict. Configuration turns adoption into filling in a form.

**A hardcoded identifier format silently rejects valid users.** `^\d{12}$` means an
institution with 8-digit roll numbers cannot register a single student. The failure is not a
missing feature; it is every registration failing validation. Because the same regex is
duplicated in `ValidPrnValidator.java` and `schemas.ts`, changing it means finding both.

**A hardcoded programme dropdown is a data model failure, not a UI one.** Programmes live in
a `<select>` in `RegisterPage.tsx` and as free text in `batch_id`. Nothing can query "all
students in Computer Science, 2026 intake" because that relationship does not exist in the
schema. Modelling Department → Program → Branch → Batch converts three unstructured strings
into queryable structure — which is also what makes the placement analytics genuinely useful.

**Role names encode one institution's org chart.** `ROLE_PLACEMENT_HEAD` is a *permission
set* wearing a *job title*. Separating the two — a stable authority (`ROLE_INSTITUTION_STAFF`)
with a configurable label — means a bootcamp can call them "Student Success" without touching
`@PreAuthorize`. This is the standard reason to name roles after what they may *do*, never
after what an org chart calls them.

**Seed data is read as intent.** An evaluator opening `seed-demo-data.sql` and finding
CDAC PRNs concludes the product is a CDAC project with a generic label bolted on.

**Backward compatibility matters because you have running data.** Any refactor that renames
`ROLE_PLACEMENT_HEAD` without an alias invalidates every JWT currently issued and every seeded
role row. The design below keeps old names resolving.

---

# Step 3 — Target architecture

## 3.1 Configuration, in three tiers

```
Tier 1  Platform defaults        config-repo/application.yml       ships with the product
Tier 2  Institution settings     institutions + institution_settings tables, editable in-app
Tier 3  Per-request resolution   TenantContext, resolved by filter from the JWT claim
```

Tier 2 is the important one: an institution administrator changes the identifier label from
"PRN" to "Roll Number" in the UI, and both the backend validator and the frontend form pick
it up on the next request. Nothing is rebuilt.

## 3.2 New entities

```
institution (1) ──< department (1) ──< program (1) ──< branch
      │                                     │
      │                                     └──< batch ──< student_profile
      ├──< institution_settings  (1:1, key-value + typed columns)
      ├──< user / job / company / drive / announcement …   [Phase 2: institution_id]
      └──< role_label            (staff role display name per institution)
```

- **`institution`** — name, code, logo URL, address, email, phone, website, theme colour,
  academic year, status.
- **`institution_settings`** — `student_identifier_label`, `student_identifier_regex`,
  `student_identifier_required`, `staff_role_label`, `batch_label`, feature toggles.
  Typed columns for the ones the backend enforces; a key-value overflow table for the rest.
- **`department` → `program` → `branch`** — the academic hierarchy, administered in-app.
  A bootcamp creates one department and three programmes; a university creates forty.
- **`batch`** — belongs to a program, has a label, start year, end year, status. Replaces the
  free-text `batch_id`. Any format works because the label is just a string the institution
  chose; the *structure* is what the system queries on.

## 3.3 Identifier validation, made configurable

Replace `@ValidPrn` with `@ValidStudentIdentifier`, which resolves the pattern at validation
time from institution settings instead of a compiled-in constant:

```java
@ValidStudentIdentifier   // reads label + regex from InstitutionSettings via TenantContext
private String studentIdentifier;
```

`@ValidPrn` stays, deprecated, delegating to the new validator with the legacy default — so
nothing currently compiled breaks. The column `prn` is renamed `student_identifier` with the
old name kept as a generated alias in Phase 1, then dropped in Phase 2.

The frontend fetches `GET /api/v1/institution/public-config` at boot and builds its Yup
schema from the returned regex, so the two can no longer drift apart. That single endpoint is
what removes the duplicated regex problem permanently.

## 3.4 Roles — stable authority, configurable label

| Authority (in code, in JWT, in `@PreAuthorize`) | Default display label | Configurable to |
|---|---|---|
| `ROLE_STUDENT` | Student | Learner, Trainee, Participant |
| `ROLE_ALUMNI` | Alumni | Graduate, Former Student |
| `ROLE_INSTITUTION_STAFF` | Institution Staff | Placement Head, Career Officer, Training Coordinator, Student Success Lead |
| `ROLE_PLATFORM_ADMIN` | Platform Admin | — (platform-level, not institution-level) |

Backward compatibility is explicit: `Role.from("ROLE_PLACEMENT_HEAD")` resolves to
`ROLE_INSTITUTION_STAFF`, and `ROLE_ADMIN` to `ROLE_PLATFORM_ADMIN`. Existing tokens, seeded
rows and Postman requests keep working through the transition.

Display labels never appear in `@PreAuthorize`. Authority is code; label is data.

## 3.5 Multi-tenancy (Phase 2) — discriminator column, not schema-per-tenant

Three options, and why one wins:

| Approach | Isolation | Operational cost | Verdict |
|---|---|---|---|
| Database per tenant | Strongest | A migration run per institution; connection pool per tenant | Overkill here |
| Schema per tenant | Strong | Flyway per schema; MySQL makes this awkward | No |
| **Discriminator column** | Adequate with enforcement | One migration, one pool | **Chosen** |

Enforcement is what makes the discriminator safe, and it must be systematic rather than
per-query:

1. **`TenantContext`** — a `ThreadLocal` holding the institution id, populated by a filter
   from the `institutionId` JWT claim, cleared in a `finally` block.
2. **Hibernate `@Filter`** on every tenant-owned entity, enabled once per session in an
   interceptor. A developer who forgets a `WHERE institution_id = ?` still gets scoped
   results, because the filter adds it.
3. **`@PrePersist`** stamping `institution_id` from the context, so inserts cannot be
   mis-attributed.
4. **Unique constraints re-keyed** — `users.email` becomes unique per institution, not
   globally. This is the change most likely to be missed, and it is the one that breaks
   registration across tenants.
5. **An integration test per repository** asserting cross-tenant reads return empty. Without
   these tests the design is a hope, not a control.

MongoDB (feed service) gets the same treatment via a mandatory `institutionId` field and a
repository base class that injects it into every query.

## 3.6 What deliberately stays

- Product name **LegacyLoop**, package root `com.legacyloop`, `LL-` error prefix, database
  names. A platform has a brand; that is not institution coupling.
- Single-tenant deployment remains fully supported: one institution row, seeded at bootstrap,
  and `TenantContext` resolves to it. **Multi-tenancy is opt-in, not mandatory** — this is
  what keeps Phase 2 from being a breaking change.

---

# Staged execution plan

**Phase 1 — now, low risk, no schema rewrites**

1. `Role` enum rename with backward-compatible aliases
2. `Institution` + `InstitutionSettings` entities, migration, admin API, bootstrap defaults
3. `@ValidStudentIdentifier` replacing `@ValidPrn` (deprecated alias retained)
4. `/api/v1/institution/public-config` — one source of truth for branding, identifier label
   and regex, consumed by the frontend at boot
5. Department / Program / Branch / Batch entities + admin CRUD
6. Frontend: branding provider, dynamic identifier field, programme/batch dropdowns fed from
   the API, staff role label, `/placement` → `/staff`
7. Neutral seed data (TechNova, FutureSoft, CloudSphere, NextGen Systems)
8. Documentation, Swagger, Postman, README de-branded

**Phase 2 — after the demo**

9. `institution_id` on every tenant-owned table, backfilled to the bootstrap institution
10. `TenantContext` + resolution filter + JWT `institutionId` claim
11. Hibernate `@Filter` on every entity, `@PrePersist` stamping
12. Unique constraints re-keyed per institution
13. Cross-tenant isolation tests, one per repository
14. Institution self-registration and onboarding flow

---

# Step 6 (stated up front so it can be checked) — definition of done

Phase 1 is complete when a new institution can:

- [ ] set name, logo, address, contact details, website and theme colour without a rebuild
- [ ] define their own student identifier label and format, enforced identically on both ends
- [ ] create their own departments, programmes, branches and batches in the UI
- [ ] rename the staff role to their own vocabulary
- [ ] start from empty or neutral demo data with no reference to any real institution
- [ ] read documentation containing no institution-specific terminology

Phase 2 is complete when, additionally:

- [ ] two institutions on one deployment cannot see each other's users, jobs, applications,
      posts or analytics — proven by an isolation test per repository, not by inspection
