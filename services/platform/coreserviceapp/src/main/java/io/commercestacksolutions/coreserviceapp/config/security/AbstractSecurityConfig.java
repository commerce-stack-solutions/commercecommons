package io.commercestacksolutions.coreserviceapp.config.security;

import io.commercestacksolutions.coreserviceapp.dataaccess.approle.entity.AppRoleEntity;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Extensible template-method base class for Spring Security JWT Resource Server
 * configuration with RBAC authority mapping (Open-Closed Principle).
 *
 * <p>Applications subclass {@code AbstractSecurityConfig} with {@code @Configuration},
 * {@code @EnableWebSecurity}, and {@code @EnableMethodSecurity(prePostEnabled = true)},
 * expose the {@code @Bean SecurityFilterChain} delegating to
 * {@link #buildSecurityFilterChain(HttpSecurity)}, and override only their app-specific
 * hooks such as {@link #getAllowedOrigins()} and
 * {@link #configureCustomAuthorizeHttpRequests(AuthorizeHttpRequestsConfigurer.AuthorizationManagerRequestMatcherRegistry)}.</p>
 */
public abstract class AbstractSecurityConfig {

    private final BaseJwtClaimsExtractor jwtClaimsExtractor;

    protected AbstractSecurityConfig(BaseJwtClaimsExtractor jwtClaimsExtractor) {
        this.jwtClaimsExtractor = jwtClaimsExtractor;
    }

    protected BaseJwtClaimsExtractor getJwtClaimsExtractor() {
        return jwtClaimsExtractor;
    }

    /**
     * Allowed CORS origin patterns for this application (typically bound from {@code @Value}).
     */
    protected abstract String[] getAllowedOrigins();

    /**
     * Builds the standard stateless JWT resource server {@link SecurityFilterChain}.
     */
    protected SecurityFilterChain buildSecurityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(this::createCorsConfiguration))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(this::configureAuthorizeHttpRequests)
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))
                .headers(headers -> headers.frameOptions(frameOptions -> frameOptions.sameOrigin()));

        customizeHttpSecurity(http);
        return http.build();
    }

    /**
     * Default HTTP authorization rules. Subclasses normally override
     * {@link #configureCustomAuthorizeHttpRequests} rather than replacing this entire method.
     */
    protected void configureAuthorizeHttpRequests(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry auth) {
        auth.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll();
        auth.requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll();
        configureCustomAuthorizeHttpRequests(auth);
        auth.requestMatchers("/admin/api/**").authenticated();
        auth.anyRequest().authenticated();
    }

    /**
     * Extension hook for app-specific {@code requestMatchers} (e.g. {@code /public/api/**},
     * actuator health endpoints, or {@code /h2-console/**}). Invoked before
     * {@code /admin/api/**} and {@code anyRequest().authenticated()}.
     */
    protected void configureCustomAuthorizeHttpRequests(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry auth) {
        // Default: no additional public endpoints
    }

    /**
     * Extension hook for customizing CORS configuration.
     */
    protected CorsConfiguration createCorsConfiguration(HttpServletRequest request) {
        CorsConfiguration configuration = new CorsConfiguration();
        String[] origins = getAllowedOrigins();
        configuration.setAllowedOriginPatterns(
                origins != null && origins.length > 0 ? Arrays.asList(origins) : Collections.singletonList("*"));
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
        configuration.setAllowedHeaders(Collections.singletonList("*"));
        configuration.setExposedHeaders(Collections.singletonList("Authorization"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);
        return configuration;
    }

    /**
     * Extension hook invoked right before {@link HttpSecurity#build()} for additional
     * security customization (custom filters, exception handling, headers, etc.).
     */
    protected void customizeHttpSecurity(HttpSecurity http) throws Exception {
        // Default: no additional customization
    }

    /**
     * Converts JWT roles and permissions (via {@link BaseJwtClaimsExtractor}) into
     * Spring Security {@link SimpleGrantedAuthority} objects.
     */
    protected JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(this::convertJwtToAuthorities);
        return converter;
    }

    protected Collection<GrantedAuthority> convertJwtToAuthorities(Jwt jwt) {
        Set<AppRoleEntity> roles = jwtClaimsExtractor.extractRoles(jwt);
        return roles.stream()
                .flatMap(role -> {
                    Stream<SimpleGrantedAuthority> roleAuthorities = authoritiesFor(role.getName());
                    Stream<SimpleGrantedAuthority> permissionAuthorities = role.getPermissionRefs().stream()
                            .flatMap(permission -> authoritiesFor(permission.getName()));
                    return Stream.concat(roleAuthorities, permissionAuthorities);
                })
                .collect(Collectors.toSet());
    }

    protected Stream<SimpleGrantedAuthority> authoritiesFor(String name) {
        if (name == null) {
            return Stream.empty();
        }
        String normalized = normalizeAuthorityName(name);
        return normalized.equals(name)
                ? Stream.of(new SimpleGrantedAuthority(name))
                : Stream.of(new SimpleGrantedAuthority(name), new SimpleGrantedAuthority(normalized));
    }

    protected String normalizeAuthorityName(String id) {
        return id.replace('/', ':');
    }
}
