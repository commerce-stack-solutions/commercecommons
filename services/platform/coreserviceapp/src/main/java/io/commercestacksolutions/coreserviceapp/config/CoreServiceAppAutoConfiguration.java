package io.commercestacksolutions.coreserviceapp.config;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;

@AutoConfiguration
@ComponentScan(
        basePackages = "io.commercestacksolutions.coreserviceapp",
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ANNOTATION,
                classes = AutoConfiguration.class
        )
)
@EntityScan(basePackages = "io.commercestacksolutions.coreserviceapp.dataaccess")
public class CoreServiceAppAutoConfiguration {
}
