package io.commercestacksolutions.corebusinessentities.facade.channel.guard;

import io.commercestacksolutions.commons.exception.NotFoundException;
import io.commercestacksolutions.corebusinessentities.dataaccess.channel.entity.ChannelEntity;
import io.commercestacksolutions.corebusinessentities.dataaccess.country.entity.CountryEntity;
import io.commercestacksolutions.corebusinessentities.service.channel.ChannelService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link DefaultChannelCountryGuard}.
 *
 * <p>Verifies that the guard correctly enforces channel-country access control
 * and supports custom replacement via Spring's {@code @ConditionalOnMissingBean}.</p>
 */
class DefaultChannelCountryGuardTest {

    private ChannelService channelService;
    private DefaultChannelCountryGuard guard;

    @BeforeEach
    void setUp() {
        channelService = mock(ChannelService.class);
        guard = new DefaultChannelCountryGuard(channelService);
    }

    @Test
    void assertCountryAllowedInChannel_channelNotFound_throwsNotFoundException() {
        when(channelService.getChannel("unknown-channel")).thenReturn(null);

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> guard.assertCountryAllowedInChannel("unknown-channel", "DE"),
                "Non-existent channel must throw NotFoundException");
        assertThat(ex.getMessage()).contains("unknown-channel");
    }

    @Test
    void assertCountryAllowedInChannel_countryAllowed_doesNotThrow() throws NotFoundException {
        CountryEntity de = countryEntity("DE");
        ChannelEntity channel = channelEntity("dach", Set.of(de));
        when(channelService.getChannel("dach")).thenReturn(channel);

        guard.assertCountryAllowedInChannel("dach", "DE");
    }

    @Test
    void assertCountryAllowedInChannel_countryNotAllowed_throwsNotFoundException() {
        CountryEntity de = countryEntity("DE");
        ChannelEntity channel = channelEntity("dach", Set.of(de));
        when(channelService.getChannel("dach")).thenReturn(channel);

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> guard.assertCountryAllowedInChannel("dach", "US"),
                "Country not in channel's allowedCountryRefs must throw NotFoundException");
        assertThat(ex.getMessage())
                .contains("US")
                .contains("dach")
                .doesNotContain("price");
    }

    @Test
    void assertCountryAllowedInChannel_nullCountryKeyInRestrictedChannel_throwsNotFoundException() {
        CountryEntity de = countryEntity("DE");
        ChannelEntity channel = channelEntity("dach", Set.of(de));
        when(channelService.getChannel("dach")).thenReturn(channel);

        assertThrows(NotFoundException.class,
                () -> guard.assertCountryAllowedInChannel("dach", null),
                "Null countryKey in a restricted channel must throw NotFoundException");
    }

    @Test
    void assertCountryAllowedInChannel_channelWithNoCountryRestrictions_alwaysAllowed() throws NotFoundException {
        ChannelEntity channel = channelEntity("unrestricted", new HashSet<>());
        when(channelService.getChannel("unrestricted")).thenReturn(channel);

        guard.assertCountryAllowedInChannel("unrestricted", "US");
        guard.assertCountryAllowedInChannel("unrestricted", "JP");
    }

    @Test
    void assertCountryAllowedInChannel_channelWithNullAllowedCountries_alwaysAllowed() throws NotFoundException {
        ChannelEntity channel = channelEntity("null-restriction", null);
        when(channelService.getChannel("null-restriction")).thenReturn(channel);

        guard.assertCountryAllowedInChannel("null-restriction", "US");
    }

    @Test
    void assertCountryAllowedInChannel_multipleCountries_matchesCorrectOne() throws NotFoundException {
        CountryEntity de = countryEntity("DE");
        CountryEntity at = countryEntity("AT");
        CountryEntity ch = countryEntity("CH");
        ChannelEntity channel = channelEntity("dach", new HashSet<>(Set.of(de, at, ch)));
        when(channelService.getChannel("dach")).thenReturn(channel);

        guard.assertCountryAllowedInChannel("dach", "DE");
        guard.assertCountryAllowedInChannel("dach", "AT");
        guard.assertCountryAllowedInChannel("dach", "CH");
    }

    @Test
    void assertCountryAllowedInChannel_multipleCountries_rejectsUnknownOne() {
        CountryEntity de = countryEntity("DE");
        CountryEntity at = countryEntity("AT");
        ChannelEntity channel = channelEntity("dach", new HashSet<>(Set.of(de, at)));
        when(channelService.getChannel("dach")).thenReturn(channel);

        assertThrows(NotFoundException.class,
                () -> guard.assertCountryAllowedInChannel("dach", "US"),
                "Country not in allowedCountryRefs must be rejected");
    }

    @Test
    void customGuardBean_overridesDefaultViaConditionalOnMissingBean() {
        ChannelCountryGuard customGuard = (channelId, countryKey) -> {};

        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(GuardOnlyAutoConfig.class))
                .withBean(ChannelService.class, () -> mock(ChannelService.class))
                .withBean(ChannelCountryGuard.class, () -> customGuard)
                .run(context -> {
                    assertThat(context).hasSingleBean(ChannelCountryGuard.class);
                    assertThat(context.getBean(ChannelCountryGuard.class)).isSameAs(customGuard);
                });
    }

    @Configuration(proxyBeanMethods = false)
    static class GuardOnlyAutoConfig {
        @Bean
        @org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean(ChannelCountryGuard.class)
        ChannelCountryGuard channelCountryGuard(ChannelService channelService) {
            return new DefaultChannelCountryGuard(channelService);
        }
    }

    // ---- Helpers ----

    private CountryEntity countryEntity(String isoKey) {
        CountryEntity c = new CountryEntity();
        c.setIsoKey(isoKey);
        return c;
    }

    private ChannelEntity channelEntity(String id, Set<CountryEntity> allowedCountries) {
        ChannelEntity c = new ChannelEntity();
        c.setId(id);
        c.setAllowedCountryRefs(allowedCountries);
        return c;
    }
}
