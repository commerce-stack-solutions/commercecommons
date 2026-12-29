# AGENTS.md — services (Backend Platform Modules)

Rules for the shared Java 25 / Spring Boot 4.2.1 / Gradle 9.1.0 backend platform modules in `commercecommons/services/platform/`.

## Modules

- `platform/cdf-plugin/` — Gradle plugin generating JPA entities, REST entities, and schemas from CDF JSON definitions.
- `platform/commons/` — Base entity/service/facade classes, `EntityValidator`, `ValidationRule`, Lucene-like `QueryParser`, `GenericPatchMapper`, `PermissionNameParser`, exceptions, and `MetaInfo`.
- `platform/coreserviceapp/` — RBAC entities (`AppRoleEntity`, `CommonAppPermission`) and admin controllers (`/admin/api/app-roles`, `/admin/api/app-permissions`).
- `platform/corebusinessentities/` — Shared master data (`Unit`, `Currency`, `Country`, `TaxClass`, `Language`, `Channel`, `Group`, `Organization`) across all layers.

## Architecture & Standards

- Strict 4-layer architecture: `web.controller` → `facade` → `service` → `dataaccess`.
- REST conventions, `$expand`, `$info`, `$meta`, `$messages`, `q`, `sort-by`, `sort-direction`, RFC 6902 `PATCH`: see [../docs/backend/020-development/017-rest-api-conventions.md](../docs/backend/020-development/017-rest-api-conventions.md).
- Keep all platform code free of application-specific prefixes or business rules.
- **Database Migrations & Hibernate `ddl-auto` ([ADR-004](../docs/backend/010-architecture/024-adr004-database-migrations-and-ddl-strategy.md)):**
  - Flyway migration files belong **exclusively** to each service application (`src/main/resources/db/migration/` & `db/rollback/`), **never** to `commercecommons/services/platform/`.
  - Production/Default uses `ddl-auto: none` + `spring.flyway.enabled: false` (external Flyway init container / Helm pre-upgrade hook in Kubernetes); `ddl-auto: update` is only for `dev` (H2) and demo Docker Compose; `test` uses `flyway.enabled: true` + `ddl-auto: validate`.
  - Use SemVer dot notation (`V1.0.0__initial_schema.sql`). While unreleased (pre-`1.0.0`), collect schema changes into `V1.0.0__initial_schema.sql`. Post-`1.0.0`, enforce Expand/Contract + tested `db/rollback/*.rollback.sql` (`Up → Down → Up`).

## Verification

```bash
cd services/platform/cdf-plugin && ./gradlew test
cd ../.. && ./gradlew test
```
