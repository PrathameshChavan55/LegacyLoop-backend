# SQL scripts

| File | When it runs | What it does |
|---|---|---|
| `00-create-databases.sql` | automatically, on first MySQL container start | creates the three schemas and grants |
| `seed-roles.sql` | step 5 (auth-service) | roles, permissions, role_permissions, the seed admin |
| `seed-demo-data.sql` | step 12 | demo companies, jobs, students and alumni for the presentation |

Tables themselves are **never** created here - each service owns its own Flyway migrations
under `src/main/resources/db/migration`. `ddl-auto` is `validate` in every profile, so if a
migration and an entity disagree the service refuses to start instead of silently corrupting
the schema.
