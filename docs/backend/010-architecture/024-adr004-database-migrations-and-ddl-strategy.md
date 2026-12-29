# ADR-004: Database Migrations (Flyway), Hibernate `ddl-auto` Strategy, and Rollback Capability

- **Status:** Accepted
- **Date:** 2026-12-29
- **Context Issue:** [commercecommons#6](https://github.com/commerce-stack-solutions/commercecommons/issues/6)

## Context

Commerce Stack Solutions services (`priceprovider`, `productdataprovider`, and future service applications) share backend platform modules (`coreserviceapp`, `corebusinessentities`, `commons`) from `commercecommons`, while each service owns its own database schema, application-specific CDF extensions, and release lifecycle.

Two concrete operational requirements govern schema evolution in Kubernetes:

1. **Zero-downtime Rolling Updates:** During a Kubernetes rolling update, pods of the previous release (`N-1`) and pods of the new release (`N`) run concurrently against the **same database schema**.
2. **Safe Rollbacks:** If release `N` must be rolled back to `N-1`, both the application rollback and (if necessary) a database rollback to `N-1` must succeed cleanly without breaking running services or losing data.

Previously, `priceprovider` used Hibernate `ddl-auto: update` without Flyway migrations, while `productdataprovider` used Flyway with `ddl-auto: validate` in the default profile. Both configurations have severe drawbacks in production:
- `ddl-auto: update` is non-deterministic, cannot be reviewed/versioned, and never supports controlled rollbacks.
- `ddl-auto: validate` causes pods of version `N-1` (or `N`) to crash on startup whenever the database schema contains additive columns/tables from the adjacent release during a rolling update or rollback.

## Decision

### 1. Flyway Files Belong 100 % to Each Application (Never to Shared Platform Modules)

- All Flyway migrations live **exclusively** inside the owning service application:
  - `services/applications/<service>/src/main/resources/db/migration/`
  - `services/applications/<service>/src/main/resources/db/rollback/`
- Shared platform modules in `commercecommons/services/platform/` (`commons`, `coreserviceapp`, `corebusinessentities`) **never** ship Flyway migration files.
- Each service application owns its complete schema — including tables for referenced platform entities (`coreserviceapp`, `corebusinessentities`) and any application-level CDF extensions (e.g., `channel_entity.price_representation_mode`).

### 2. Environment & Profile Matrix (`ddl-auto` and Flyway Execution)

| Environment / Profile | Database | `spring.flyway.enabled` | `spring.jpa.hibernate.ddl-auto` | Rationale |
|---|---|---|---|---|
| **Default / Production / Kubernetes (Helm)** (`application.yaml` / `.yml`) | PostgreSQL | **`false`** (env-var overridable) | **`none`** (env-var overridable) | Schema is migrated externally by a dedicated Flyway init container / Helm pre-upgrade hook before pods roll out. `ddl-auto: none` guarantees rolling-update & rollback compatibility between `N-1` and `N`. |
| **Docker Compose (Demos / Fast Setup)** (`docker-compose.yml`) | PostgreSQL | `false` | **`update`** (set via env var) | Optimized for quick local demos without needing a separate migration container. |
| **`dev` Profile** (`application-dev.yaml` / `.yml`) | H2 in-memory (`MODE=PostgreSQL`) | **`false`** | **`update`** | Fast local developer startup and iteration without writing migrations for every WIP field change. Essential dev seed data is loaded by app initializers (`SetupDataImportManager` / `@Profile("dev")` initializer). |
| **`test` Profile** (`application-test.yaml` / `.yml`) | H2 in-memory (`MODE=PostgreSQL`) | **`true`** | **`validate`** | Every integration test run in CI verifies that all Flyway migrations apply cleanly and match the current JPA entity model 100 %. |

### 3. Production Execution Pattern (Kubernetes / Helm)

- Production Kubernetes deployments run Flyway **outside** the application pod using a dedicated, minimal migration image (`flyway/flyway` + `COPY src/main/resources/db/migration /flyway/sql`) executed as a **Helm Pre-Upgrade Hook / Kubernetes Init Job**.
- Concrete Helm chart packaging and hook templates are maintained in the delivery repository (`commercedelivery`).
- Service applications ship with `spring.flyway.enabled: false` and `spring.jpa.hibernate.ddl-auto: none` as safe production defaults (overridable via environment variables such as `PPS_FLYWAY_ENABLED` / `PPS_JPA_DDL_AUTO` or `PDP_FLYWAY_ENABLED` / `PDP_JPA_DDL_AUTO`).

### 4. SemVer Naming & Pre-`1.0.0` Baseline Consolidation

- Migration filenames use **SemVer dot notation**:
  - `V<major>.<minor>.<patch>__<snake_case_description>.sql`
  - Example baseline: `V1.0.0__initial_schema.sql`
  - Example post-1.0.0 migration: `V1.1.0__add_product_gtin.sql`
- **While an application is unreleased (pre-`1.0.0`):** All schema changes are consolidated into `V1.0.0__initial_schema.sql`. No rollback script is required for the initial `1.0.0` baseline.
- **Once `1.0.0` is released:** Published migration files are **immutable** (never edit checksummed `V*` files). Every subsequent schema change receives a new SemVer migration file.

### 5. Rollback Capability (Mandatory Starting Post-`1.0.0`)

Because Flyway Community Edition does not include automated `flyway undo`, rollback capability is guaranteed by combining two mandatory practices for every migration with version `> 1.0.0`:

1. **Expand / Contract Pattern (Zero-Downtime & Instant App Rollback):**
   - **Expand (Release `N`):** Only additive, backward-compatible changes (new nullable columns or columns with defaults, new tables, new indexes). Never rename columns, narrow types, or drop columns/tables in the same release.
   - Because release `N-1` runs with `ddl-auto: none`, an immediate Kubernetes rollback from `N` to `N-1` succeeds **without touching the database**.
   - **Contract (Release `N+1`):** Destructive cleanup (dropping obsolete columns/tables or tightening `NOT NULL` constraints) is deferred until release `N` is stable in production and rollback to `N-1` is no longer needed.
2. **Tested Rollback SQL Scripts (`db/rollback/`):**
   - Every migration `> 1.0.0` (`db/migration/V<semver>__<desc>.sql`) must be paired with a rollback script at:
     `src/main/resources/db/rollback/V<semver>__<desc>.rollback.sql`
   - An automated CI test (`FlywayMigrationAndRollbackTest`) verifies for every migration `> 1.0.0` that the corresponding `.rollback.sql` exists and that **`Migrate (Up) → Rollback (Down) → Re-Migrate (Up)`** completes cleanly without errors.

## Consequences

- **Positive:**
  - Kubernetes rolling updates and instant rollbacks between `N-1` and `N` work reliably without Hibernate startup failures.
  - Each service remains fully decoupled in schema evolution and release cadence while still reusing platform entities from `commercecommons`.
  - Schema drift between JPA entities and SQL migrations is caught immediately in CI via the `test` profile (`flyway.enabled: true` + `ddl-auto: validate`).
  - Local `dev` startup stays fast on H2 with `ddl-auto: update`.
- **Trade-offs:**
  - When a platform entity in `commercecommons/services/platform/` gains a column, every consuming service application adds that column to its own `db/migration/` (and `db/rollback/` post-`1.0.0`) as part of adopting the platform update.
  - Destructive schema changes span two releases (Expand in `N`, Contract in `N+1`).

## Related Documents

- [ADR-001: Database Selection and Scalability](021-adr001.md)
- [Development Guide – Data Access Layer](../020-development/011-development-guide-data-access-layer.md)
- [Testing Guide](../020-development/030-testing.md)
