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

## Verification

```bash
cd services/platform/cdf-plugin && ./gradlew test
cd ../.. && ./gradlew test
```
