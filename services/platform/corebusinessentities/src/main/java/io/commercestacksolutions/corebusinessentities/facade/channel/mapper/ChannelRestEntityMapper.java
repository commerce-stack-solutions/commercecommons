package io.commercestacksolutions.corebusinessentities.facade.channel.mapper;

import io.commercestacksolutions.commons.mapper.AbstractMapper;
import io.commercestacksolutions.commons.mapper.RestResponseMappingContext;
import io.commercestacksolutions.commons.web.rest.InfoAuditableRestEntity;
import io.commercestacksolutions.corebusinessentities.dataaccess.channel.entity.ChannelEntity;
import io.commercestacksolutions.corebusinessentities.dataaccess.country.entity.CountryEntity;
import io.commercestacksolutions.corebusinessentities.facade.channel.restentity.ChannelRestEntity;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Set;

/**
 * Maps {@link ChannelEntity} to {@link ChannelRestEntity} responses.
 *
 * <p>Applications that extend {@code ChannelEntity} / {@code ChannelRestEntity} via CDF
 * can subclass this mapper (marking the subclass {@code @Primary @Component}) and override
 * {@link #convertExtensions(ChannelEntity, ChannelRestEntity, RestResponseMappingContext)}
 * to populate domain-specific fields (Open-Closed Principle).</p>
 */
@Component
public class ChannelRestEntityMapper extends AbstractMapper<ChannelEntity, ChannelRestEntity, RestResponseMappingContext> {

    @Override
    public ChannelRestEntity createTarget() {
        return new ChannelRestEntity();
    }

    @Override
    public void convert(ChannelEntity source, ChannelRestEntity target, RestResponseMappingContext context) {
        target.setId(source.getId());

        // Map allowedCountryRefs to Set<String> of ISO keys
        if (source.getAllowedCountryRefs() != null) {
            Set<String> countryRefs = new HashSet<>();
            for (CountryEntity country : source.getAllowedCountryRefs()) {
                if (country != null && country.getIsoKey() != null) {
                    countryRefs.add(country.getIsoKey());
                }
            }
            target.setAllowedCountryRefs(countryRefs);
        } else {
            target.setAllowedCountryRefs(new HashSet<>());
        }

        convertExtensions(source, target, context);

        if (context.shouldExpand("$info")) {
            addInfoSection(source, target, context);
        }
    }

    /**
     * Extension hook for subclasses to map application-specific CDF extension fields
     * from {@link ChannelEntity} onto {@link ChannelRestEntity}.
     */
    protected void convertExtensions(ChannelEntity source, ChannelRestEntity target, RestResponseMappingContext context) {
        // Default no-op; subclasses override for domain-specific Channel extensions.
    }

    private void addInfoSection(ChannelEntity source, ChannelRestEntity target, RestResponseMappingContext context) {
        InfoAuditableRestEntity info = new InfoAuditableRestEntity();
        if (context.expandWithAnyOf(new String[]{"$info", "$info.createdAt"})) {
            info.setCreatedAt(source.getCreatedAt());
        }
        if (context.expandWithAnyOf(new String[]{"$info", "$info.lastModifiedAt"})) {
            info.setLastModifiedAt(source.getLastModifiedAt());
        }
        target.setInfo(info);
    }
}
