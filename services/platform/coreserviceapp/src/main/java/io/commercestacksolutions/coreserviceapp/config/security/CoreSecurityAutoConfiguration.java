package io.commercestacksolutions.coreserviceapp.config.security;

import io.commercestacksolutions.commons.config.security.ApiContextResolver;
import io.commercestacksolutions.commons.config.security.AuthorizationContext;
import io.commercestacksolutions.coreserviceapp.config.CoreServiceAppAutoConfiguration;
import io.commercestacksolutions.coreserviceapp.service.approle.AppRoleService;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Lazy;

/**
 * Auto-configuration providing default extensible security beans when applications
 * supply their {@link CoreOidcProperties} and {@link AbstractApiContextResolver} subclasses
 * without needing custom overrides (Open-Closed Principle).
 *
 * <p>Every bean is guarded with {@link ConditionalOnMissingBean}, so any application can
 * register a custom subclass (e.g. overriding anonymous-user permissions or JWT claim
 * extraction) and cleanly replace the default bean.</p>
 */
@AutoConfiguration(after = CoreServiceAppAutoConfiguration.class)
public class CoreSecurityAutoConfiguration {

    @Bean
    @ConditionalOnBean(CoreOidcProperties.class)
    @ConditionalOnMissingBean(BaseJwtClaimsExtractor.class)
    public BaseJwtClaimsExtractor jwtClaimsExtractor(
            CoreOidcProperties oidcProperties,
            @Lazy AppRoleService appRoleService) {
        return new BaseJwtClaimsExtractor(oidcProperties, appRoleService);
    }

    @Bean
    @ConditionalOnBean(BaseJwtClaimsExtractor.class)
    @ConditionalOnMissingBean(AuthorizationContext.class)
    public BaseAuthorizationContext authorizationContext(
            BaseJwtClaimsExtractor jwtClaimsExtractor,
            @Lazy AppRoleService appRoleService) {
        return new BaseAuthorizationContext(jwtClaimsExtractor, appRoleService);
    }

    @Bean(name = "permissionSecurityService")
    @ConditionalOnBean({AuthorizationContext.class, ApiContextResolver.class})
    @ConditionalOnMissingBean(BasePermissionSecurityService.class)
    public BasePermissionSecurityService permissionSecurityService(
            AuthorizationContext authorizationContext,
            ApiContextResolver apiContextResolver) {
        return new BasePermissionSecurityService(authorizationContext, apiContextResolver);
    }
}
