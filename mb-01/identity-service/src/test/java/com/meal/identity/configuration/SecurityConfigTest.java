
package com.meal.identity.configuration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

@SpringJUnitConfig(classes = {
        SecurityConfig.class,
        SecurityConfigTest.TestConfig.class
})
class SecurityConfigTest {

    @Autowired
    SecurityConfig securityConfig;

    @Autowired
    SecurityFilterChain securityFilterChain;

    @TestConfiguration
    static class TestConfig {

        @Bean
        CustomJwtDecoder customJwtDecoder() {
            return mock(CustomJwtDecoder.class);
        }
    }

    @Test
    void filterChain_ShouldCreateSecurityFilterChain() {
        assertNotNull(securityFilterChain);
    }

    @Test
    void jwtAuthenticationConverter_ShouldCreateConverter() {
        JwtAuthenticationConverter converter =
                securityConfig.jwtAuthenticationConverter();

        assertNotNull(converter);
    }

    @Test
    void jwtAuthenticationConverter_WithMultipleAuthorities_ShouldConvertCorrectly() {
        JwtAuthenticationConverter converter =
                securityConfig.jwtAuthenticationConverter();

        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .claim("scope", "ROLE_ADMIN,READ_PRODUCT,WRITE_PRODUCT")
                .build();

        var authentication = converter.convert(jwt);

        assertNotNull(authentication);
        assertNotNull(authentication.getAuthorities());

        var authorities = authentication.getAuthorities();

        assertEquals(3, authorities.size());

        assertTrue(authorities.stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority())));

        assertTrue(authorities.stream()
                .anyMatch(a -> "READ_PRODUCT".equals(a.getAuthority())));

        assertTrue(authorities.stream()
                .anyMatch(a -> "WRITE_PRODUCT".equals(a.getAuthority())));
    }

    @Test
    void jwtAuthenticationConverter_WithSingleAuthority_ShouldConvertCorrectly() {
        JwtAuthenticationConverter converter =
                securityConfig.jwtAuthenticationConverter();

        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .claim("scope", "ROLE_USER")
                .build();

        var authentication = converter.convert(jwt);

        assertNotNull(authentication);
        assertNotNull(authentication.getAuthorities());

        var authorities = authentication.getAuthorities();

        assertEquals(1, authorities.size());
        assertEquals(
                "ROLE_USER",
                authorities.iterator().next().getAuthority()
        );
    }

    @Test
    void jwtAuthenticationConverter_WithEmptyScope_ShouldReturnEmptyAuthorities() {
        JwtAuthenticationConverter converter =
                securityConfig.jwtAuthenticationConverter();

        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .claim("scope", "")
                .build();

        var authentication = converter.convert(jwt);

        assertNotNull(authentication);
        assertNotNull(authentication.getAuthorities());
        assertTrue(authentication.getAuthorities().isEmpty());
    }
}
