---
name: entity-creation-update
description: 'Use when creating a new full-stack domain entity or updating an existing entity across backend persistence, service, facade, REST API, and Angular frontend.'
---

# Goal
- Create a fully working full-stack domain entity, from persistence to frontend visualization, or update an existing entity with a new field or relation.
- To achieve this goal, several phases need to be completed to implement the changes.

## Before You Start: Platform vs. Application Decision

Before creating any entity, determine **where it belongs**:

| Entity type | Module |
|------------|--------|
| Reusable core reference data (used by multiple services) | `services/platform/corebusinessentities` |
| RBAC / security concept | `services/platform/coreserviceapp` or `services/platform/commons` |
| Shared utility or base abstraction | `services/platform/commons` |
| Application-specific domain entity (e.g., PriceRow, Product) | `services/applications/<service>` (e.g. `priceprovider`, `productdataprovider`) |

**Key rules:**
- Platform modules must **not** import from any application package (`priceproviderservice.*`, `productdataprovider.*`, …)
- Integration tests (`@SpringBootTest`, `@WebMvcTest`) must live in the service application, not in platform modules
- Unit tests (no Spring context) may live in the platform module's test sources
- `MessageKeys` classes in each module contain **only the keys used by that module** — add new keys only to the owning module's `MessageKeys`
- After moving or adding a platform entity, consuming service applications must ensure `@EntityScan` covers all `dataaccess` packages from all platform modules

See [Development Guide](../../../docs/backend/020-development/010-development-guide.md) and [Definition of Done](../definition-of-done/SKILL.md) for the full module overview and mandatory quality gates.

# Phase 1 - Domain Entity Setup - Data Access Layer
- All core entities and RestEntities are metadata-driven and generated from Class Definition Format (CDF) JSON files.
- Start with the data model (entity) setup / data model changes by editing or creating a CDF JSON file in the appropriate module's `src/main/resources/cdf` directory.
  - Make sure the CDF definition implements `AuditableEntity` and fields `OffsetDateTime createdAt`, `OffsetDateTime lastModifiedAt` exist.
- If required introduce repository / update repository methods / query.
- **Database Migrations (Flyway) — Mandatory Rules ([ADR-004](../../../docs/backend/010-architecture/024-adr004-database-migrations-and-ddl-strategy.md)):**
  - Flyway migrations belong **100 % to each service application** (`services/applications/<service>/src/main/resources/db/migration/` & `db/rollback/`). **Never** add Flyway SQL files to `commercecommons/services/platform/`.
  - If you add or modify an entity (platform or app-specific), update the consuming service application's Flyway migration:
    - **Pre-`1.0.0` (unreleased apps):** Consolidate all schema changes into `V1.0.0__initial_schema.sql` (SemVer dot notation; no rollback script needed yet).
    - **Post-`1.0.0`:** Add a new SemVer migration (`V<major>.<minor>.<patch>__<desc>.sql`) that is **backward-compatible with version `N-1`** (Expand/Contract pattern for Kubernetes rolling updates & instant rollbacks) AND add a matching rollback script at `db/rollback/V<major>.<minor>.<patch>__<desc>.rollback.sql` verified by `FlywayMigrationAndRollbackTest` (`Up → Down → Up`). Never modify already-released `V*` migrations.
  - **Hibernate `ddl-auto`:** Keep `ddl-auto: none` and `spring.flyway.enabled: false` in production/default configs (external Flyway init container in Kubernetes). Use `ddl-auto: update` only in `dev` (H2, `flyway.enabled: false`) or demo Compose, and `flyway.enabled: true` + `ddl-auto: validate` in the `test` profile so CI catches any entity↔SQL mismatch immediately.
- If you introduce or extend entities with enum also introduce a (NEW ENTITY)TypeEnumConstraint based on `io.commercestacksolutions.commons.dataaccess.dbupdate.AbstractEnumConstraintUpdater` when applicable.

## Relevant Resources during this phase
- see [024-adr004-database-migrations-and-ddl-strategy.md](../../../docs/backend/010-architecture/024-adr004-database-migrations-and-ddl-strategy.md)
- see [011-development-guide-data-access-layer.md](../../../docs/backend/020-development/011-development-guide-data-access-layer.md)
- see [016-cdf-code-generation-guide.md](../../../docs/backend/020-development/016-cdf-code-generation-guide.md)

# Phase 2 - Update Service Layer
- introduce or extend an Entity Service that makes use of an interface
  - e.g. public interface MyEntityService extends EntityService<MyEntity>
  - start with a minimal file first when creating new Entity Service
- introduce validators for the Entity on Service Layer as typically required
  - e.g. MyEntityMandatoryFieldsRule, MyEntityReferenceExistsRule, MyEntityAvoidCyclicDependencyRule, MyEntityLocalizedFieldRule

- generate new or update initial data (only if explicitly required) and sample data with Setup Dataloader (make sure it's referenced in application.yaml or application-dev.yaml)
- create or update unit tests and integration tests

## Relevant Resources during this phase
- see [012-development-guide-service-layer.md](../../../docs/backend/020-development/012-development-guide-service-layer.md)

# Phase 3 - Facade Layer, Controller Layer (REST API)
In the next step you plan implement changes to the REST API by using facade layer, RestEntity and Mappers to convert similar to the existing entities

expected API calls for an entity :
- GET /admin/api/(entity-name-plural) - get list of entities
- GET /admin/api/(entity-name-plural)/{id} - get entity by id
- DELETE /admin/api/(entity-name-plural)/{id} - delete Entity by id
- PUT /admin/api/(entity-name-plural)/{id} - create or recreate entity (idempotent)
- PATCH /admin/api/(entity-name-plural)/{id} - patch Entity by id (JSONPatch)
- POST /admin/api/(entity-name-plural)/create - create Entity
- POST /admin/api/(entity-name-plural)/bulk-delete - bulk delete the specified entities (max. 100)
- POST /admin/api/(entity-name-plural)/bulk-create-or-update - bulk create or update the specified entities (max. 100), check if smart matching and update by id is required (no natural business key available, only technical key)

- implement / use ValidationRule for PatchValidator (patch handling) - e.g. for id ImmutableFieldsRule, LocalizedFieldValidationRule, MandatoryFieldsRule
- implement required service methods, required repository methods and JPQ queries
  - use checked exceptions and pass them through to web / controller level and handle in ExceptionHandlerAdvice wherever possible
- implement $expand feature for GET calls ($meta, $include, $info, $messages)

- create or update web integration tests (controller based tests) (Happy Path and Angry Path Requests)
- update the postmancollection accordingly (Happy Path and Angry Path Requests with validations)

## Relevant Resources during this phase
- see [013-development-guide-facade-layer.md](../../../docs/backend/020-development/013-development-guide-facade-layer.md), [014-development-guide-controller-layer.md](../../../docs/backend/020-development/014-development-guide-controller-layer.md)

# Phase 4 - Extend REST API with Query Capabilities
make sure the query capabilities work for a new entity too 
- GET /admin/api/(entity-name-plural) - get list of entities

- create or update web integration tests (controller based tests) (Happy Path and Angry Path Requests)
- update the postmancollection accordingly (Happy Path and Angry Path Requests) - and please note if you test them run the spring application with the dev profile (this ensures the sample and test data is loaded accordingly)

## Relevant Resources during this phase
- see [020-query-filtering-implementation.md](../../../docs/backend/030-features/020-query-filtering-implementation.md)

# Phase 5 - Frontend / App Updates
introduce updates of the frontend app to support new entities or fields

pages that are required
- list view with:
  - paging
  - sorting
  - filtering
  - delete action button for selected items (bulk-delete)
  - add button
- Detail view 
- Add New Form / Edit Form, with Save, Cancel and Delete Button
- Routes for every page / view (make sure routes exist)
- Link to the listview on menu sidebar and home page

- make use of existing components if possible
  - if you create new form field components make them generally usable 
- make use $meta as expand parameter information on edit form pages / enum selector component

## Relevant Resources during this phase
- see [010-development-guide.md](../../../docs/frontend/020-development/010-development-guide.md)

## Translations
Texts in templates (labels, form field names, button labels, Action names, Statuses, page names,etc..) need to be inserted via transloco translation keys. (introduce new translation keys only if really required)
Make use of the [SKILL.md](../translation/SKILL.md)
### Relevant Resources during this phase
- see [030-i18n-guide.md](../../../docs/frontend/020-development/030-i18n-guide.md)

# Phase 6 - Mandatory Testing, Newman/Postman & Documentation (Definition of Done)

Every entity creation or update MUST complete **all** verification and documentation steps defined in [Definition of Done](../definition-of-done/SKILL.md):

1. **Unit Tests (Backend & Frontend):**
   - Add/extend unit tests for mappers, validators, guards, query helpers, and Angular services/components (`./gradlew test` and `npm run build && npm test` must pass).
2. **Integration, Controller & Security Tests:**
   - Add/extend `@SpringBootTest` + `MockMvc` controller tests covering **Happy Path** and **Angry Path** (`400`, `404`, `405`, `409`), plus RBAC security tests against the real `SecurityConfig` (no `TestSecurityConfig` bypass).
   - Verify `FlywayMigrationAndRollbackTest`, `DevProfileStartupTest`, and `ServiceInitializationControllerIntegrationTest` pass.
3. **Postman Collection & Newman Execution:**
   - Extend the service's Postman collection (`postman/*-postmancollection.json`) with Happy Path and Angry Path requests and `pm.test(...)` assertions.
   - Start the service in the `dev` profile on a fresh database and **execute the collection with Newman** (`newman run`) per [`postman-collection-tester`](../postman-collection-tester/SKILL.md).
4. **Technical Documentation (Mandatory):**
   - Update `docs/architecture.md`, relevant `commercecommons/docs/` guides, OpenAPI/Swagger annotations, service `README.md`, and root `README.md`.
5. **User Guide / Handbuch (Mandatory):**
   - Update the application User Guide (e.g., `docs/userguide/de/010_handbuch.md`) and business guides with new fields, UI workflows, filters, visibility/RBAC rules, and API quick-reference entries.


