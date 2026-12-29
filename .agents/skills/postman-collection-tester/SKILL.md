---
name: postman-collection-tester
description: 'Use when running, debugging, or updating Commerce Stack Service API Postman collections (Price Provider and Product Data Provider) with Newman. Mandatory for every API change per definition-of-done.'
---

# Goal

Maintain and execute the Postman collections via **Newman** for Commerce Stack backend services (`priceprovider` and `productdataprovider`) to verify all Admin API and Public API endpoints end-to-end against a running Spring Boot instance.

> **Mandatory Rule ([`definition-of-done`](../definition-of-done/SKILL.md)):** Every new or modified REST endpoint, query filter, validation rule, or RBAC behavior MUST be covered in the service's Postman collection (Happy Path + Angry Path) **and executed via Newman** before finishing the task.

---

## Service Collection Locations

| Service | Collection | Environment | Service Directory |
|---|---|---|---|
| **Price Provider (`pps`)** | `postman/pps-postmancollection.json` | `postman/pps-environment.json` | `priceprovider/services/applications/priceprovider` |
| **Product Data Provider (`pdp`)** | `postman/pdp-postmancollection.json` | `postman/pdp-environment.json` | `productdatamanager/services/applications/productdataprovider` |

---

## Prerequisites

### 1. Start the Service with the `dev` Profile

Always run against a **fresh** in-memory H2 database in the `dev` profile (collections create, mutate, and delete records and are designed for a single deterministic run per fresh DB).

**Price Provider:**
```bash
cd priceprovider/services/applications/priceprovider
./gradlew bootRun --args='--spring.profiles.active=dev'
```

**Product Data Provider:**
```bash
cd productdatamanager/services/applications/productdataprovider
./gradlew bootRun --args='--spring.profiles.active=dev --service-config.initialize.essential-data-on=true --service-config.initialize.sample-data-on=true'
```
*(Enabling `essential-data-on=true` and `sample-data-on=true` pre-loads countries, languages, sample channels, and sample products immediately on startup so Public API and Health folders can run even without Keycloak; when Keycloak is running on port `8081`, the full collection including `Authentication` and Admin API folders runs end-to-end.)*

Wait until `Started ...Application` appears in the logs (or `GET http://localhost:8080/actuator/health` returns `200`).

### 2. Newman CLI

Install globally or run on demand with `npx`:

```bash
npm install -g newman newman-reporter-html
# or without global install:
npx --yes newman --version
```

---

## Running Collections with Newman

### Price Provider (`pps`)

```bash
cd priceprovider/services/applications/priceprovider
npx --yes newman run postman/pps-postmancollection.json \
  --env-var "baseUrl=http://localhost:8080" \
  --reporters cli
```

Run a specific folder only (e.g., without Keycloak for public endpoints):
```bash
npx --yes newman run postman/pps-postmancollection.json \
  --env-var "baseUrl=http://localhost:8080" \
  --folder "Health" \
  --folder "Public Price API" \
  --reporters cli
```

### Product Data Provider (`pdp`)

Full collection (requires Keycloak on `http://localhost:8081` with `priceprovider` realm and PDM roles):
```bash
cd productdatamanager/services/applications/productdataprovider
npx --yes newman run postman/pdp-postmancollection.json \
  -e postman/pdp-environment.json \
  --env-var "baseUrl=http://localhost:8080" \
  --reporters cli
```

Standalone folders (no Keycloak required — validates Health & Public Product API against `dev` service with sample data loaded):
```bash
cd productdatamanager/services/applications/productdataprovider
npx --yes newman run postman/pdp-postmancollection.json \
  -e postman/pdp-environment.json \
  --env-var "baseUrl=http://localhost:8080" \
  --folder "Health" \
  --folder "Public Product API (Read-Only)" \
  --reporters cli
```

---

## Updating a Collection (Mandatory Checklist)

Whenever you add or modify an API endpoint, field, filter, status code, or RBAC rule:

1. **Add Happy Path requests** with explicit `pm.test(...)` assertions verifying HTTP status, JSON schema/fields, pagination (`$info.paging`), and business semantics.
2. **Add Angry Path requests** covering:
   - `400 Bad Request` (validation errors, unknown reference IDs, invalid `q` / `sort-by` fields, immutable field PATCH)
   - `401 Unauthorized` / `403 Forbidden` (missing token, insufficient RBAC role, e.g. `?preview=true` without `Product:preview`)
   - `404 Not Found` (unknown ID/SKU, unknown channel, disallowed country, missing channel opt-in, hidden status)
   - `405 Method Not Allowed` (write HTTP methods against read-only Public APIs)
   - `409 Conflict` (duplicate natural key/SKU, deleting a still-referenced entity such as a Channel)
3. **Keep Hoppscotch & Newman compatibility:** Use `pm.environment.set(...)` / `pm.environment.get(...)` for token and dynamic ID passing.
4. **Keep Sample Data aligned:** Update `src/main/resources/initialize/sample/*.json` if new relations or channels are required (e.g., `Channel.0010.json` priority `80`, `Product.0010.json` priority `90`).
5. **Execute with Newman** on a fresh `dev` instance and confirm **0 failed assertions**.
6. **Update Docs:** Update Technical Docs (`docs/architecture.md`, service `README.md`) and User Guide (`docs/userguide/...`) if endpoints, sample data, or usage changed.

---

## Relevant Resources

- [Postman Collection Guide](../../../docs/backend/020-development/040-postman.md)
- [Definition of Done Skill](../definition-of-done/SKILL.md)
- Newman documentation: <https://www.npmjs.com/package/newman>
