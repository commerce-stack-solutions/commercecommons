---
name: definition-of-done
description: 'Mandatory Definition of Done for every feature, entity, API, security, or UI change across all Commerce Stack Solutions repositories: Unit Tests, Integration/Controller & Security Tests, Postman/Newman API Tests (extended and executed), Technical Documentation, and User Guide (Handbuch).'
---

# Definition of Done — Commerce Stack Solutions

Every feature, entity change, API addition/modification, security/RBAC update, or UI change across Commerce Stack Solutions repositories (`commercecommons`, `priceprovider`, `productdatamanager`, and any future service) is **only complete** when **all five** pillars below are fulfilled and verified before opening or marking a PR ready for review.

---

## 1. Unit Tests (Extended & Executed)

- **Backend (Java / JUnit 5 / Mockito):**
  - Add or extend fast unit tests without Spring context for mappers, validators, guards, query builders, strategies, and helper classes.
  - Platform unit tests live in `commercecommons/services/platform/<module>/src/test/java/...`.
  - Service unit tests live in `services/applications/<service>/src/test/java/...`.
- **Frontend (Angular / Vitest):**
  - Add or extend `.spec.ts` unit tests for models/helpers, services (e.g., `buildPatchOperations`, query builders), components, and permission gating.
- **Execution (mandatory):**
  - Backend: `./gradlew test` (must pass 100%).
  - Frontend: `npm run build && npm test` (must pass 100%).

---

## 2. Integration, Controller & Security Tests (Extended & Executed)

- **Controller / Web Integration Tests (`@SpringBootTest` + `MockMvc`):**
  - Cover **Happy Path** (create, read, list, sort, page, filter `q`, `$expand`, `PUT`, RFC 6902 `PATCH`, delete/bulk where applicable) and **Angry Path** (`400 Bad Request`, `404 Not Found`, `405 Method Not Allowed`, `409 Conflict` including FK delete protection).
- **Security / RBAC Tests (against real `SecurityConfig`, NO `TestSecurityConfig` bypass):**
  - Verify `401 Unauthorized` (unauthenticated on `/admin/api/**`), `403 Forbidden` (missing role/permission, namespace isolation between `*.admin:*` and `*.public:*`), and allowed roles (`Admin`, `Contributor`, `Reader`, `AnonymousUser`, `Previewer`, etc.).
- **Database & Profile Verification:**
  - `FlywayMigrationAndRollbackTest` passes (`V1.0.0` baseline + post-`1.0.0` `Up -> Down -> Up` rollback compliance per ADR-004).
  - `DevProfileStartupTest` verifies `dev` profile startup (`DevDataInitializer` matches Flyway seeds).
  - `ServiceInitializationControllerIntegrationTest` verifies idempotent essential & sample data loading when setup data files changed.
- **Execution (mandatory):**
  - Run `./gradlew :test` in every affected service application (and `./gradlew test` in `commercecommons`).

---

## 3. Postman Collection & Newman Tests (Extended & Executed)

- **Maintain the Service Postman Collection:**
  - Price Provider: `services/applications/priceprovider/postman/pps-postmancollection.json`
  - Product Data Provider: `services/applications/productdataprovider/postman/pdp-postmancollection.json`
  - Add or update requests and `pm.test(...)` assertions for **every** new or modified REST endpoint — covering both **Happy Path** and **Angry Path** (including `400`, `403`, `404`, `405`, `409`) as well as sample-data expectations.
- **Execute with Newman (mandatory):**
  - Start the service cleanly with `--spring.profiles.active=dev` (loading essential + sample data on a fresh H2 DB) and run `newman run` (or `npx --yes newman run`) against the updated collection/folders.
  - Follow the [`postman-collection-tester`](../postman-collection-tester/SKILL.md) skill for exact commands and prerequisites.
  - Document the executed Newman command and test/assertion pass count in the PR description.

---

## 4. Technical Documentation (Always Updated)

Never leave technical documentation out of date after code or schema changes. Always inspect and update the relevant files:

- **Service Architecture / Technical Guide:**
  - `docs/architecture.md` (e.g., `productdatamanager/docs/architecture.md`)
  - Platform guides in `commercecommons/docs/backend/` and `commercecommons/docs/frontend/` when platform modules or shared patterns change.
  - Service-specific technical docs (e.g., `priceprovider/services/doc/`).
- **READMEs & API Contracts:**
  - Service `services/applications/<service>/README.md` (endpoints, query/sort parameters, RBAC permissions/roles, Flyway/profile behavior, Postman/Newman instructions).
  - Repository root `README.md` (feature status, menu entries, build/test commands).
  - OpenAPI / Swagger annotations (`@Tag`, `@Operation`, `@Parameter`, `@Schema`, `@ApiResponse`) on all new/modified controllers and DTOs.

---

## 5. User Guide / Handbuch (Always Updated)

Every user-visible or API-consumer-visible change MUST be reflected in the User Guide:

- **Product Data Manager:** `productdatamanager/docs/userguide/de/010_handbuch.md`
- **Price Provider / Platform Business Guides:** `commercecommons/docs/backend/030-features/` and `priceprovider/services/doc/`
- Always update:
  - Navigation / menu items, form fields, list columns & filters, detail views, and validation hints.
  - Visibility rules (e.g., channel opt-in, country allow-lists, preview mode, localization fallbacks).
  - RBAC role & permission matrices (including new roles/permissions and Keycloak setup notes).
  - REST API quick-reference tables and HTTP status code explanations.
  - Sample data descriptions for Service Initialization.

---

## Final Pre-PR Checklist

- [ ] Unit tests added/updated (backend + frontend) and **executed green**
- [ ] Integration, Controller & Security tests added/updated and **executed green**
- [ ] Postman collection extended (Happy + Angry Paths) and **executed green via Newman**
- [ ] Technical documentation (`architecture.md`, `docs/`, `README.md`, OpenAPI annotations) updated
- [ ] User Guide / Handbuch updated
- [ ] Feature branch pushed and PR opened against `develop` (never direct push to `develop`/`master`)
