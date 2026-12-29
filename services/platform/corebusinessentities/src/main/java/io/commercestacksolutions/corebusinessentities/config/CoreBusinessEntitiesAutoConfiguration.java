package io.commercestacksolutions.corebusinessentities.config;

import io.commercestacksolutions.corebusinessentities.facade.channel.guard.ChannelCountryGuard;
import io.commercestacksolutions.corebusinessentities.facade.channel.guard.DefaultChannelCountryGuard;
import io.commercestacksolutions.corebusinessentities.service.channel.ChannelService;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;

@AutoConfiguration
@ComponentScan(basePackages = "io.commercestacksolutions.corebusinessentities")
@EntityScan(basePackages = "io.commercestacksolutions.corebusinessentities.dataaccess")
public class CoreBusinessEntitiesAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(ChannelCountryGuard.class)
    public ChannelCountryGuard channelCountryGuard(ChannelService channelService) {
        return new DefaultChannelCountryGuard(channelService);
    }
}
