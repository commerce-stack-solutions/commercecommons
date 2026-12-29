# AGENTS.md — commercecommons

Central platform rules and orientation for AI agents (and humans) working in **Commerce Stack Solutions** repositories.

## Purpose

`commercecommons` is the **Single Source of Truth** for:
- **Backend platform modules** (`services/platform/`: `cdf-plugin`, `commons`, `coreserviceapp`, `corebusinessentities`) — see [services/AGENTS.md](services/AGENTS.md).
- **Frontend shared Angular libraries** (`apps-libs/`: `core`, `corebusiness`) — see [apps-libs/AGENTS.md](apps-libs/AGENTS.md).
- **Core architecture, development guides & standards** (`docs/backend/`, `docs/frontend/`) — see [docs/README.md](docs/README.md).
- **Shared AI Agent Skills** (`.agents/skills/`).

Consuming application repositories (`priceprovider`, `productdatamanager`, …) reference these modules via sibling checkout (`../commercecommons`) and MUST NOT copy them.

## Shared AI Agent Skills

Located in `.agents/skills/` (consult before implementing matching tasks in any Commerce Stack repository):

- [**Definition of Done**](.agents/skills/definition-of-done/SKILL.md): **Mandatory for every task** — requires extending & executing Unit Tests, Integration/Controller & Security Tests, Postman/Newman API Tests, Technical Documentation, and User Guide (Handbuch).
- [**Entity Creation & Update**](.agents/skills/entity-creation-update/SKILL.md): Full-stack domain entity implementation across persistence, service, facade, REST API, and Angular frontend.
- [**Query Filtering**](.agents/skills/query-filtering/SKILL.md): Lucene-like `q` parameter filtering across repository, service, facade, and controller layers.
- [**Bulk Operations**](.agents/skills/bulk-operations/SKILL.md): Bulk create-or-update endpoints with ID-based updates and smart/natural-key matching.
- [**Security & RBAC**](.agents/skills/security-rbac/SKILL.md): Role-based access control, JWT/OIDC authentication, and organization-scoped data access.
- [**Angular Components**](.agents/skills/angular-components/SKILL.md): Standalone Angular 22 components, signals, zoneless OnPush change detection, reactive forms, and reusable UI components.
- [**Translation**](.agents/skills/translation/SKILL.md): Multi-language support and MessageKeys across backend and frontend.
- [**Postman Collection Tester**](.agents/skills/postman-collection-tester/SKILL.md): Running, debugging, and extending service Postman collections with Newman (`priceprovider`, `productdataprovider`).

## Build & Test Verification

Before opening any PR against `develop`:

```bash
# Backend platform modules + CDF plugin (JDK 25)
cd services/platform/cdf-plugin && ./gradlew test
cd ../.. && ./gradlew test

# Shared Angular libraries (Node 26)
cd ../apps-libs && npm ci && npm run build && npm test
```

## Contribution Guidelines

- Keep all platform modules and libraries **strictly app-agnostic** (no hardcoded brand names, permission prefixes, or domain-specific entity logic).
- **Mandatory Definition of Done:** Always extend and execute **Unit Tests**, **Integration/Controller & Security Tests**, and **Postman/Newman Tests** (for affected services), and always update both **Technical Documentation** and the **User Guide / Handbuch** (see [definition-of-done](.agents/skills/definition-of-done/SKILL.md)).
- Always use feature branches and open pull requests against `develop`; never push directly to `develop` or `master`.
- Commit messages follow conventional commits (`feat:`, `fix:`, `chore:`, `docs:`).
- Do not refactor beyond task scope; align with existing patterns documented in `docs/`.
