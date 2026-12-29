package io.commercestacksolutions.corebusinessentities.facade.channel.guard;

import io.commercestacksolutions.commons.exception.NotFoundException;

/**
 * Guard interface that determines whether a given country is permitted to be served
 * through a specific sales channel.
 *
 * <p>Implementations of this interface are called by Public APIs (such as Price Provider
 * or Product Data Provider) before looking up channel-scoped resources. If the channel does
 * not exist or the country is not allowed in the requested channel, the guard raises a
 * {@link NotFoundException}.</p>
 *
 * <h2>Extensibility</h2>
 * <p>The default implementation ({@link DefaultChannelCountryGuard}) validates against the
 * channel's {@code allowedCountryRefs} set and is auto-configured via
 * {@code CoreBusinessEntitiesAutoConfiguration} when no custom {@link ChannelCountryGuard}
 * bean is present. Applications can replace or extend it by providing their own Spring bean
 * implementing {@link ChannelCountryGuard} or subclassing {@link DefaultChannelCountryGuard}.</p>
 */
public interface ChannelCountryGuard {

    /**
     * Validates that the given {@code countryKey} is permitted in the specified channel.
     *
     * @param channelId  the channel to validate against (e.g., {@code "dach-sales-channel"})
     * @param countryKey the ISO Alpha-2 country code to check (e.g., {@code "DE"})
     * @throws NotFoundException if the channel does not exist or the country is not
     *                           in the channel's allowed country list
     */
    void assertCountryAllowedInChannel(String channelId, String countryKey) throws NotFoundException;
}
