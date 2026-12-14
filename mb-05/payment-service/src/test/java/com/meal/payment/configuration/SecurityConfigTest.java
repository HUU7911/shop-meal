
package com.meal.payment.configuration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SecurityConfigTest {

    private SecurityConfig securityConfig;

    @BeforeEach
    void setUp() {
        securityConfig = new SecurityConfig();
    }

    // 1. Kiểm tra SecurityConfig được khởi tạo
    @Test
    void securityConfig_ShouldBeCreated() {
        assertNotNull(securityConfig);
    }

    // 2. Kiểm tra annotation Configuration
    @Test
    void securityConfig_ShouldHaveConfigurationAnnotation() {
        assertTrue(
                SecurityConfig.class.isAnnotationPresent(
                        org.springframework.context.annotation.Configuration.class
                )
        );
    }

    // 3. Kiểm tra annotation EnableWebSecurity
    @Test
    void securityConfig_ShouldHaveEnableWebSecurityAnnotation() {
        assertTrue(
                SecurityConfig.class.isAnnotationPresent(
                        org.springframework.security.config.annotation.web.configuration.EnableWebSecurity.class
                )
        );
    }

    // 4. Kiểm tra annotation EnableMethodSecurity
    @Test
    void securityConfig_ShouldHaveEnableMethodSecurityAnnotation() {
        assertTrue(
                SecurityConfig.class.isAnnotationPresent(
                        org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity.class
                )
        );
    }

    // 5. Kiểm tra phương thức filterChain có annotation Bean
    @Test
    void filterChain_ShouldHaveBeanAnnotation() throws Exception {
        assertTrue(
                SecurityConfig.class
                        .getDeclaredMethod(
                                "filterChain",
                                org.springframework.security.config.annotation.web.builders.HttpSecurity.class
                        )
                        .isAnnotationPresent(
                                org.springframework.context.annotation.Bean.class
                        )
        );
    }

    // 6. Kiểm tra phương thức jwtAuthenticationConverter có annotation Bean
    @Test
    void jwtAuthenticationConverter_ShouldHaveBeanAnnotation() throws Exception {
        assertTrue(
                SecurityConfig.class
                        .getDeclaredMethod("jwtAuthenticationConverter")
                        .isAnnotationPresent(
                                org.springframework.context.annotation.Bean.class
                        )
        );
    }

    // 7. Kiểm tra tạo JwtAuthenticationConverter thành công
    @Test
    void jwtAuthenticationConverter_ShouldReturnValidConverter() {

        JwtAuthenticationConverter converter =
                securityConfig.jwtAuthenticationConverter();

        assertNotNull(converter);
        assertInstanceOf(JwtAuthenticationConverter.class, converter);
    }

    // 8. Kiểm tra chuyển đổi JWT thành Authentication
    @Test
    void jwtAuthenticationConverter_ShouldConvertJwtSuccessfully() {

        Jwt jwt = createJwt("user123", List.of("read", "write"));

        JwtAuthenticationConverter converter =
                securityConfig.jwtAuthenticationConverter();

        var authentication = converter.convert(jwt);

        assertNotNull(authentication);
        assertEquals("user123", authentication.getName());
    }

    // 9. Kiểm tra authority không có tiền tố SCOPE_
    @Test
    void jwtAuthenticationConverter_ShouldNotAddScopePrefix() {

        Jwt jwt = createJwt("user123", List.of("read", "write"));

        JwtAuthenticationConverter converter =
                securityConfig.jwtAuthenticationConverter();

        var authentication = converter.convert(jwt);

        assertNotNull(authentication);

        Collection<String> authorities = authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        assertTrue(authorities.contains("read"));
        assertTrue(authorities.contains("write"));

        assertFalse(authorities.contains("SCOPE_read"));
        assertFalse(authorities.contains("SCOPE_write"));
    }

    // 10. Kiểm tra JWT không có scope
    @Test
    void jwtAuthenticationConverter_ShouldReturnNoAuthorities_WhenScopeIsMissing() {

        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject("user123")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();

        JwtAuthenticationConverter converter =
                securityConfig.jwtAuthenticationConverter();

        var authentication = converter.convert(jwt);

        assertNotNull(authentication);

        Collection<String> authorities = authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        // Không có scope nên không được sinh ra quyền read/write
        assertFalse(authorities.contains("read"));
        assertFalse(authorities.contains("write"));

        // Không được sinh ra quyền có tiền tố SCOPE_
        assertFalse(authorities.stream()
                .anyMatch(authority -> authority.startsWith("SCOPE_")));
    }

    // Hàm tạo JWT phục vụ kiểm thử
    private Jwt createJwt(String subject, List<String> scopes) {

        return Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject(subject)
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(3600))
                .claim("scope", String.join(" ", scopes))
                .build();
    }
}
