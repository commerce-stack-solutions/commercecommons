# AGENTS.md — apps-libs (Shared Angular Libraries)

Standalone Angular 22 / TypeScript 6 library workspace for `core` and `corebusiness`.

## Build Order & Commands

`corebusiness` depends on `core` — always build `core` first (`npm run build` enforces this):

```bash
cd apps-libs
npm ci
npm run build   # ng build core && ng build corebusiness
npm test        # Vitest unit tests
```

Outputs are written to `apps-libs/dist/core` and `apps-libs/dist/corebusiness` for sibling consuming apps (`priceprovider`, `productdatamanager`, …).

## Rules

- Keep libraries **strictly app-agnostic**: consume `CORE_APP_CONFIG` (`provideCoreAppConfig`) for brand, permission prefix, API base URL, and OIDC settings.
- Use standalone components (Angular 22 default), signals, `ChangeDetectionStrategy.OnPush` (zoneless-safe), native control flow (`@if`, `@for`), and `inject()`.
- Follow [../.agents/skills/angular-components/SKILL.md](../.agents/skills/angular-components/SKILL.md) and [../docs/frontend/020-development/010-development-guide.md](../docs/frontend/020-development/010-development-guide.md).
