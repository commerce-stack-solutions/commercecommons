import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, provideRouter, Router } from '@angular/router';
import { TranslocoTestingModule } from '@jsverse/transloco';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { MessageTranslationService } from '../../../service/message-translation.service';
import { PermissionService } from '../../../service/permission.service';
import { SessionService } from '../../../service/session.service';
import { ChannelsService } from '../../../service/channel/channels.service';
import { CountriesService } from '../../../service/country/countries.service';
import { ChannelFormComponent } from './channel-form.component';

describe('ChannelFormComponent ($meta-driven priceRepresentationMode)', () => {
  function setup(options: { id?: string | null; meta?: any; channel?: any }) {
    const channelsServiceMock = {
      getMeta: vi.fn().mockReturnValue(of(options.meta ?? { identityFields: ['id'], mandatoryFields: ['id'] })),
      getChannel: vi.fn().mockReturnValue(of(options.channel ?? { id: options.id ?? 'ch-1', allowedCountryRefs: [] })),
      createChannel: vi.fn().mockReturnValue(of({ id: 'new-ch' })),
      patchChannel: vi.fn().mockReturnValue(of({ id: options.id ?? 'ch-1' })),
    };

    TestBed.configureTestingModule({
      imports: [
        ChannelFormComponent,
        TranslocoTestingModule.forRoot({
          langs: { en: {} },
          translocoConfig: { availableLangs: ['en'], defaultLang: 'en' },
        }),
      ],
      providers: [
        provideRouter([]),
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: { paramMap: { get: (key: string) => (key === 'id' ? (options.id ?? null) : null) } },
          },
        },
        { provide: ChannelsService, useValue: channelsServiceMock },
        { provide: CountriesService, useValue: { getCountries: vi.fn().mockReturnValue(of({ items: [], $info: { paging: { page: 0, 'total-pages': 1 } } })) } },
        { provide: SessionService, useValue: { language: signal('en') } },
        { provide: PermissionService, useValue: { hasWritePermission: () => true } },
        { provide: MessageTranslationService, useValue: { translateMessage: (m: any) => m.message ?? '' } },
      ],
    });

    vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    const fixture = TestBed.createComponent(ChannelFormComponent);
    fixture.detectChanges();
    return { fixture, component: fixture.componentInstance, channelsServiceMock };
  }

  it('omits priceRepresentationMode field, required validator, and create payload when $meta lacks it (PDM)', () => {
    const { fixture, component, channelsServiceMock } = setup({
      meta: { identityFields: ['id'], mandatoryFields: ['id'] },
    });

    expect(component.hasPriceRepresentationMode()).toBe(false);
    expect((fixture.nativeElement as HTMLElement).querySelector('label[for="priceRepresentationMode"]')).toBeNull();

    component.form.patchValue({ id: 'pdm-channel', allowedCountryRefs: ['DE'] });
    expect(component.form.valid).toBe(true);

    component.onSubmit();
    expect(channelsServiceMock.createChannel).toHaveBeenCalledWith({
      id: 'pdm-channel',
      allowedCountryRefs: ['DE'],
    });
  });

  it('requires and submits priceRepresentationMode when $meta defines it (Price Provider)', () => {
    const { fixture, component, channelsServiceMock } = setup({
      meta: {
        identityFields: ['id'],
        mandatoryFields: ['id', 'priceRepresentationMode'],
        enumValues: { priceRepresentationMode: ['FORCE_GROSS', 'FORCE_NET'] },
      },
    });

    expect(component.hasPriceRepresentationMode()).toBe(true);
    expect((fixture.nativeElement as HTMLElement).querySelector('label[for="priceRepresentationMode"]')).not.toBeNull();

    component.form.patchValue({ id: 'pp-channel', allowedCountryRefs: ['DE'] });
    expect(component.form.valid).toBe(false);

    component.form.patchValue({ priceRepresentationMode: 'FORCE_NET' });
    expect(component.form.valid).toBe(true);

    component.onSubmit();
    expect(channelsServiceMock.createChannel).toHaveBeenCalledWith({
      id: 'pp-channel',
      allowedCountryRefs: ['DE'],
      priceRepresentationMode: 'FORCE_NET',
    });
  });

  it('does not emit /priceRepresentationMode patch in edit mode when $meta lacks it', () => {
    const { component } = setup({
      id: 'pdm-channel',
      channel: {
        id: 'pdm-channel',
        allowedCountryRefs: ['DE'],
        $meta: { identityFields: ['id'], mandatoryFields: ['id'] },
      },
    });

    component.form.patchValue({ allowedCountryRefs: ['DE', 'AT'] });
    expect(component.buildPatchOperations()).toEqual([
      { op: 'replace', path: '/allowedCountryRefs', value: ['DE', 'AT'] },
    ]);
  });
});
