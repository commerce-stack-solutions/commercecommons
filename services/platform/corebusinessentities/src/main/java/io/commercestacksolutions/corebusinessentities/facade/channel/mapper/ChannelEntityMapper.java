package io.commercestacksolutions.corebusinessentities.facade.channel.mapper;

import io.commercestacksolutions.commons.mapper.AbstractMapper;
import io.commercestacksolutions.commons.mapper.RestRequestMappingContext;
import io.commercestacksolutions.commons.mapper.exception.DataMappingException;
import io.commercestacksolutions.corebusinessentities.commons.messagekeys.MessageKeys;
import io.commercestacksolutions.corebusinessentities.dataaccess.channel.entity.ChannelEntity;
import io.commercestacksolutions.corebusinessentities.dataaccess.country.entity.CountryEntity;
import io.commercestacksolutions.corebusinessentities.facade.channel.restentity.ChannelRestEntity;
import io.commercestacksolutions.corebusinessentities.service.country.CountryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Maps {@link ChannelRestEntity} requests to {@link ChannelEntity}.
 *
 * <p>Applications that extend {@code ChannelEntity} / {@code ChannelRestEntity} via CDF
 * can subclass this mapper (marking the subclass {@code @Primary @Component}) and override
 * {@link #convertExtensions(ChannelRestEntity, ChannelEntity, RestRequestMappingContext)}
 * to map domain-specific fields (Open-Closed Principle).</p>
 */
@Component
public class ChannelEntityMapper extends AbstractMapper<ChannelRestEntity, ChannelEntity, RestRequestMappingContext<String>> {

    private final CountryService countryService;

    @Autowired
    public ChannelEntityMapper(CountryService countryService) {
        this.countryService = countryService;
    }

    @Override
    public ChannelEntity createTarget() {
        return new ChannelEntity();
    }

    @Override
    public void convert(ChannelRestEntity source, ChannelEntity target, RestRequestMappingContext<String> context) throws DataMappingException {
        target.setId(context.getId());

        // Handle countryRefs - resolve each country ref to a CountryEntity
        if (source.getAllowedCountryRefs() != null && !source.getAllowedCountryRefs().isEmpty()) {
            Set<CountryEntity> allowedCountries = new HashSet<>();
            for (String countryRef : source.getAllowedCountryRefs()) {
                CountryEntity country = countryService.getCountry(countryRef);
                if (country == null) {
                    Map<String, String> params = new HashMap<>();
                    params.put("entityType", "Country");
                    params.put("idField", "isoKey");
                    params.put("id", countryRef);
                    throw new DataMappingException(MessageKeys.ERROR_MAPPING_ENTITY_NOT_FOUND, params);
                }
                allowedCountries.add(country);
            }
            target.setAllowedCountryRefs(allowedCountries);
        } else {
            target.setAllowedCountryRefs(new HashSet<>());
        }

        convertExtensions(source, target, context);
    }

    /**
     * Extension hook for subclasses to map application-specific CDF extension fields
     * from {@link ChannelRestEntity} onto {@link ChannelEntity}.
     */
    protected void convertExtensions(ChannelRestEntity source, ChannelEntity target, RestRequestMappingContext<String> context) throws DataMappingException {
        // Default no-op; subclasses override for domain-specific Channel extensions.
    }
}
