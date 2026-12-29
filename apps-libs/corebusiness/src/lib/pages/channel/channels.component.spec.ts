import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, provideRouter } from '@angular/router';
import { TranslocoTestingModule } from '@jsverse/transloco';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { PermissionService } from '../../service/permission.service';
import { SessionService } from '../../service/session.service';
import { ChannelsService } from '../../service/channel/channels.service';
import { ChannelsComponent } from './channels.component';

describe('ChannelsComponent ($meta-driven priceRepresentationMode)', () => {
  function setup(channelListResponse: any) {
    const channelsServiceMock = {
      getChannels: vi.fn().mockReturnValue(of(channelListResponse)),
      bulkDeleteChannels: vi.fn().mockReturnValue(of(undefined)),
    };

    TestBed.configureTestingModule({
      imports: [
        ChannelsComponent,
        TranslocoTestingModule.forRoot({
          langs: { en: {} },
          translocoConfig: { availableLangs: ['en'], defaultLang: 'en' },
        }),
      ],
      providers: [
        provideRouter([]),
        { provide: ActivatedRoute, useValue: { queryParams: of({}) } },
        { provide: ChannelsService, useValue: channelsServiceMock },
        { provide: SessionService, useValue: { language: signal('en') } },
        {
          provide: PermissionService,
          useValue: {
            isLoggedIn: () => true,
            hasWritePermission: () => true,
            hasDeletePermission: () => true,
          },
        },
      ],
    });

    const fixture = TestBed.createComponent(ChannelsComponent);
    fixture.detectChanges();
    return { fixture, component: fixture.componentInstance };
  }

  it('hides priceRepresentationMode column and filter when backend $meta omits it (e.g. PDM)', () => {
    const { fixture, component } = setup({
      items: [{ id: 'web-de', allowedCountryRefs: ['DE'] }],
      $info: { paging: { page: 0, 'page-size': 50, 'total-items': 1, 'total-pages': 1 } },
      $meta: { identityFields: ['id'], mandatoryFields: ['id'] },
    });

    expect(component.hasPriceRepresentationMode()).toBe(false);
    expect(component.filterConfigs().map((c) => c.field)).toEqual(['id', 'allowedCountryRefs']);
    const headerText = (fixture.nativeElement as HTMLElement).querySelector('thead')?.textContent ?? '';
    expect(headerText).not.toContain('priceRepresentationMode');
  });

  it('shows priceRepresentationMode column and filter when backend $meta defines it (e.g. Price Provider)', () => {
    const { fixture, component } = setup({
      items: [{ id: 'dach', allowedCountryRefs: ['DE'], priceRepresentationMode: 'FORCE_GROSS' }],
      $info: { paging: { page: 0, 'page-size': 50, 'total-items': 1, 'total-pages': 1 } },
      $meta: {
        identityFields: ['id'],
        mandatoryFields: ['id', 'priceRepresentationMode'],
        enumValues: { priceRepresentationMode: ['FORCE_GROSS', 'FORCE_NET'] },
      },
    });

    expect(component.hasPriceRepresentationMode()).toBe(true);
    expect(component.filterConfigs().map((c) => c.field)).toContain('priceRepresentationMode');
    const bodyText = (fixture.nativeElement as HTMLElement).querySelector('tbody')?.textContent ?? '';
    expect(bodyText).toContain('FORCE_GROSS');
  });
});
