package io.commercestacksolutions.coreserviceapp.config.security;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AbstractApiContextResolverTest {

    private final AbstractApiContextResolver adminAndPublicResolver = new AbstractApiContextResolver() {
        @Override
        protected String getAdminPermissionPrefix() {
            return "app.admin";
        }

        @Override
        protected String getPublicPermissionPrefix() {
            return "app.public";
        }
    };

    private final AbstractApiContextResolver adminOnlyResolver = new AbstractApiContextResolver() {
        @Override
        protected String getAdminPermissionPrefix() {
            return "pdm.admin";
        }
    };

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
        SecurityContextHolder.clearContext();
    }

    @Test
    void resolvesAdminPrefixFromAdminPath() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/admin/api/entities");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        assertEquals("app.admin", adminAndPublicResolver.getCurrentPermissionPrefix());
        assertEquals("pdm.admin", adminOnlyResolver.getCurrentPermissionPrefix());
    }

    @Test
    void resolvesPublicPrefixFromPublicPathWhenConfigured() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/public/api/prices");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        assertEquals("app.public", adminAndPublicResolver.getCurrentPermissionPrefix());
        assertThrows(IllegalStateException.class, adminOnlyResolver::getCurrentPermissionPrefix);
    }

    @Test
    void fallsBackToAuthenticationAuthoritiesWhenNoRequestContext() {
        var adminAuth = new UsernamePasswordAuthenticationToken(
                "admin", "pw", AuthorityUtils.createAuthorityList("app.admin:Channel:read"));
        SecurityContextHolder.getContext().setAuthentication(adminAuth);
        assertEquals("app.admin", adminAndPublicResolver.getCurrentPermissionPrefix());

        var publicAuth = new UsernamePasswordAuthenticationToken(
                "public", "pw", AuthorityUtils.createAuthorityList("app.public:PriceRow:read"));
        SecurityContextHolder.getContext().setAuthentication(publicAuth);
        assertEquals("app.public", adminAndPublicResolver.getCurrentPermissionPrefix());
    }

    @Test
    void supportsCustomSubclassExtensionViaResolvePrefixFromRequest() {
        AbstractApiContextResolver customResolver = new AbstractApiContextResolver() {
            @Override
            protected String getAdminPermissionPrefix() {
                return "partner.admin";
            }

            @Override
            protected String resolvePrefixFromRequest(HttpServletRequest request) {
                if (request != null && request.getRequestURI().startsWith("/partner/api")) {
                    return "partner.b2b";
                }
                return super.resolvePrefixFromRequest(request);
            }
        };

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/partner/api/catalog");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        assertEquals("partner.b2b", customResolver.getCurrentPermissionPrefix());
    }

    @Test
    void throwsWhenNeitherRequestNorAuthenticationMatches() {
        assertThrows(IllegalStateException.class, adminAndPublicResolver::getCurrentPermissionPrefix);
    }
}
