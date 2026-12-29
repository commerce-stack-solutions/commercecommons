import { HttpClient } from '@angular/common/http';
import { computed, inject, Injectable, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import {
  RegistryConfiguration,
  RegistryService,
  SidebarMenuItem,
  SidebarMenuSection,
} from './registry.service';

const OTHER_TYPES_SECTION = 'Other Types';

/**
 * Loads an application's `menu-registry.json` configuration into the shared
 * {@link RegistryService} and exposes reactive sidebar menu signals.
 */
@Injectable({ providedIn: 'root' })
export class MenuRegistryLoader {
  private readonly http = inject(HttpClient);
  private readonly registry = inject(RegistryService);

  readonly sidebarMenuItems = signal<SidebarMenuItem[]>([]);
  readonly sidebarMenuSections = computed<SidebarMenuSection[]>(() => {
    const sections = new Map<string, SidebarMenuItem[]>();

    this.sidebarMenuItems().forEach((item) => {
      const section = item.section?.trim() || OTHER_TYPES_SECTION;
      const items = sections.get(section) ?? [];
      items.push(item);
      sections.set(section, items);
    });

    return Array.from(sections.entries()).map(([name, items]) => ({
      name,
      items,
    }));
  });

  async load(configUrl = '/assets/config/menu-registry.json'): Promise<void> {
    const configuration = await firstValueFrom(
      this.http.get<RegistryConfiguration>(configUrl),
    );
    this.sidebarMenuItems.set([
      ...(configuration.entities?.map((entity) => ({
        key: entity.type.toLowerCase(),
        type: entity.type,
        path: entity.navigationPath ?? entity.routePrefix,
        section: entity.menuSection,
        labelKey: entity.labelKey,
        icon: entity.icon,
        permission: entity.permission ?? entity.type,
        permissionMode: entity.permissionMode ?? ('entityRead' as const),
      })) ?? []),
      ...(configuration.menuItems ?? []),
    ]);

    this.registry.registerMenuConfiguration(configuration);
  }
}
