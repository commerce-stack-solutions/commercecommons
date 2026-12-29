# Commerce Stack Commons (`commercecommons`)

Shared platform modules, Angular base libraries, core architecture guides, development standards, and AI agent skills for all **Commerce Stack Solutions** applications (such as `priceprovider` and `productdatamanager`).

> **Consolidated from:** `commerce-stack-solutions/priceprovider` (`develop` @ `df66a00`) — see [Issue #1](https://github.com/commerce-stack-solutions/commercecommons/issues/1).  
> **Shared infrastructure** (Keycloak realm, PostgreSQL/Keycloak Helm charts, delivery automation) lives separately in `commercedelivery`.

## Repository Structure

```text
commercecommons/
├── services/
│   └── platform/
│       ├── cdf-plugin/            # Custom Gradle plugin for CDF code generation
│       ├── commons/               # Core utilities, exceptions, query parser, mappers, validation
│       ├── coreserviceapp/        # RBAC domain (AppRole, CommonAppPermission) & admin APIs
│       └── corebusinessentities/  # Core master data (Unit, Currency, Country, TaxClass, Language, Channel, Group, Organization)
├── apps-libs/                     # Standalone Angular 22 library workspace
│   ├── core/                      # Shared shell (Header, Sidebar), OIDC Auth, PermissionService, SessionService, generic pages & UI components
│   └── corebusiness/              # Shared master-data Angular pages & services
├── docs/
│   ├── backend/                   # Core architecture, ADRs, layered dev guides, REST/RBAC/CDF/query-filtering standards
│   └── frontend/                  # Angular architecture, component guides, i18n, menu/view registry & testing
└── .agents/
    └── skills/                    # Shared AI agent skills (entity-creation-update, angular-components, security-rbac, query-filtering, bulk-operations, translation)
```

## Sibling-Checkout Usage (Consuming Applications)

Consuming repositories (`priceprovider`, `productdatamanager`, …) reference `commercecommons` via a sibling checkout — **never copy platform code into application repos**:

```text
<workspace>/
├── commercecommons/      # this repository
├── priceprovider/
└── productdatamanager/
```

### Build & Test `commercecommons` Standalone

**Backend platform modules (JDK 25):**

```bash
cd services/platform/cdf-plugin && ./gradlew test
cd ../.. && ./gradlew test
```

**Frontend base libraries (Node 26, build `core` before `corebusiness`):**

```bash
cd apps-libs
npm ci
npm run build      # runs: ng build core && ng build corebusiness
npm test           # runs Vitest unit tests
```

The built Angular packages are emitted to:
- `apps-libs/dist/core`
- `apps-libs/dist/corebusiness`

Consuming Angular apps link them via `file:` dependencies in `package.json` combined with `"preserveSymlinks": true` in `angular.json` (and `./node_modules/*` tsconfig paths so peer dependencies resolve against the consuming app's single `@angular/core` instance).

Consuming Spring Boot services include `services/platform/*` via Gradle `projectDir` / `includeBuild`, configurable via `-PcommerceStackPlatformDir=<path>` or `COMMERCE_STACK_PLATFORM_DIR`.

## Branching & Workflow

- `develop` is the integration branch; `master` tracks releases.
- Always work on feature branches and open pull requests against `develop`.
- Use conventional commits (`feat:`, `fix:`, `chore:`, `docs:`).
