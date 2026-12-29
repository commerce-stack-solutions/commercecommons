package io.commercestacksolutions.corebusinessentities.facade.channel.guard;

import io.commercestacksolutions.commons.exception.NotFoundException;
import io.commercestacksolutions.corebusinessentities.dataaccess.channel.entity.ChannelEntity;
import io.commercestacksolutions.corebusinessentities.dataaccess.country.entity.CountryEntity;
import io.commercestacksolutions.corebusinessentities.service.channel.ChannelService;

import java.util.Set;

/**
 * Default implementation of {@link ChannelCountryGuard}.
 *
 * <p>Validates that the requested country is in the channel's {@code allowedCountryRefs} set.
 * A channel with an empty or {@code null} {@code allowedCountryRefs} set is treated as
 * unrestricted and accepts any country.</p>
 *
 * <p>Designed for Open/Closed extensibility: applications may either subclass this guard and
 * override its protected hook methods ({@link #loadChannel(String)},
 * {@link #isCountryAllowed(ChannelEntity, String)}, {@link #channelNotFound(String)},
 * {@link #countryNotAllowed(String, String)}) or provide a completely custom
 * {@link ChannelCountryGuard} Spring bean.</p>
 */
public class DefaultChannelCountryGuard implements ChannelCountryGuard {

    private final ChannelService channelService;

    public DefaultChannelCountryGuard(ChannelService channelService) {
        this.channelService = channelService;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Looks up the channel by {@code channelId}. If not found, throws {@link NotFoundException}.
     * If the channel has no {@code allowedCountryRefs} (empty or {@code null}), the country is
     * considered allowed (unrestricted channel). Otherwise checks whether {@code countryKey} is
     * present in the channel's allowed countries.</p>
     */
    @Override
    public void assertCountryAllowedInChannel(String channelId, String countryKey) throws NotFoundException {
        ChannelEntity channel = loadChannel(channelId);
        if (channel == null) {
            throw channelNotFound(channelId);
        }
        if (!isCountryAllowed(channel, countryKey)) {
            throw countryNotAllowed(channelId, countryKey);
        }
    }

    protected ChannelEntity loadChannel(String channelId) {
        return channelService.getChannel(channelId);
    }

    protected boolean isCountryAllowed(ChannelEntity channel, String countryKey) {
        Set<CountryEntity> allowedCountries = channel.getAllowedCountryRefs();
        if (allowedCountries == null || allowedCountries.isEmpty()) {
            // Channel with no country restrictions — all countries are allowed
            return true;
        }
        return countryKey != null && allowedCountries.stream()
                .anyMatch(c -> countryKey.equals(c.getIsoKey()));
    }

    protected NotFoundException channelNotFound(String channelId) {
        return new NotFoundException("Channel not found: " + channelId);
    }

    protected NotFoundException countryNotAllowed(String channelId, String countryKey) {
        return new NotFoundException(
                "Country '" + countryKey + "' is not allowed in channel '" + channelId + "'.");
    }

    protected ChannelService getChannelService() {
        return channelService;
    }
}
