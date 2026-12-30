---
name: angular-components
description: >-
  Use when creating, updating, or refactoring Angular components, pages, forms,
  or templates in apps/priceprovider/ or apps-libs/. Covers standalone
  components, signals, zoneless OnPush change detection, reactive forms, native
  control flow, and reusable UI components (localized fields, reference fields).
---

# Angular Components

Develop Angular components following the project's modern Angular conventions (standalone API, signals, zoneless change detection, `OnPush`, reactive forms, and shared UI components).

## Core Rules

1. **Standalone & OnPush:** Do **not** add `standalone: true` in new component decorators (default in Angular 20+; existing components may still have it). Always set `changeDetection: ChangeDetectionStrategy.OnPush`. Import pipes and directives explicitly.
2. **Signals & Zoneless Change Detection:** Store reactive state in `signal()` and derived state in `computed()`. Update signals (`.set()` / `.update()`) inside async callbacks (HTTP, timers) so the UI refreshes in zoneless mode. Never mutate arrays/objects in place.
3. **Inputs, Outputs & DI:** Use `input()` / `input.required()` and `output()` for new components (note: existing `LocalizedStringfieldEditComponent` and `ReferenceEditComponent` still use `@Input()`/`@Output()`). Use `inject()` instead of constructor injection.
4. **Templates:** Use native control flow (`@if`, `@for` with `track`, `@switch`). Avoid `@HostBinding`, `@HostListener`, `ngClass`, and `ngStyle` (prefer `host`, `[class]`, `[style]`). Gate actions and navigation items with `PermissionService`.
5. **Forms & Validation:** Use reactive forms, track original values for RFC 6902 `PATCH` updates, call `markAllAsTouched()` on invalid submit, and map backend `$messages` errors to field-level `fieldErrors`.
6. **Reusable UI:** Reuse `app-localized-stringfield-edit`, `app-localized-stringfield-view`, `app-reference-edit`, and `.ref-badge` instead of building ad-hoc replacements.

## Minimal Component Pattern

```typescript
@Component({
  selector: 'app-example',
  imports: [CommonModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (items().length > 0) {
      @for (item of items(); track item.id) {
        <div>{{ item.name }}</div>
      }
      <p>Total: {{ count() }}</p>
    }
  `
})
export class ExampleComponent {
  private service = inject(ExampleService);

  label = input<string>('');
  selected = output<string>();

  items = signal<Example[]>([]);
  count = computed(() => this.items().length);

  load(): void {
    this.service.getAll().subscribe(result => this.items.set(result.items));
  }
}
```

## Detailed References (Load On Demand)

- [Reusable UI Components](./references/reusable-components.md) – full examples for `localized-stringfield-edit`, `reference-edit`, `localized-stringfield-view`, and `.ref-badge`.
- [Entity Page Pattern & Form Handling](./references/entity-page-pattern.md) – list/detail/form pages, `:lang`-prefixed routes, sidebar/home navigation, PATCH change tracking, and backend `$messages` error handling.

## Project Documentation

- [Angular Development Guide](../../../docs/frontend/020-development/010-development-guide.md)
- [Localized String Field Edit Component](../../../docs/frontend/040-components/localized-stringfield-edit.md)
- [Reference Edit Component](../../../docs/frontend/040-components/reference-edit.md)
- [Security Implementation Guide](../../../docs/frontend/020-development/020-security-implementation-guide.md)
- [i18n Guide](../../../docs/frontend/020-development/030-i18n-guide.md)

## Mandatory Testing & Documentation ([Definition of Done](../definition-of-done/SKILL.md))

Every UI component/page change MUST complete and verify:
1. **Unit Tests:** Add or extend Vitest `.spec.ts` specs for services, patch/query builders, and components, and execute `npm run build && npm test` (both `apps-libs` and affected consumer apps).
2. **Backend/API & Newman Verification:** When UI changes depend on new or updated REST fields/filters, ensure corresponding backend unit, controller/integration, and Newman/Postman tests are updated and executed.
3. **Technical Documentation:** Update `docs/architecture.md`, `docs/frontend/`, and app `README.md` for new components, menu entries, or reusable patterns.
4. **User Guide / Handbuch:** Update the application User Guide (e.g., `docs/userguide/de/010_handbuch.md`) whenever navigation, forms, columns, filters, badges, or role-based UI visibility change.
