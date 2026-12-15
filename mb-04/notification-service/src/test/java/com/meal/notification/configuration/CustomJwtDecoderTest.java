package com.meal.notification.configuration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CustomJwtDecoderTest {

    private final CustomJwtDecoder decoder = new CustomJwtDecoder();

    @Test
    @DisplayName("TC08 - Giải mã JWT có cấu trúc hợp lệ")
    void decode_validJwt_returnsClaimsAndTimestamps() {
        Instant issuedAt = Instant.parse("2026-01-01T10:00:00Z");
        Instant expiresAt = Instant.parse("2027-01-01T10:00:00Z");
        String token = createJwt(issuedAt.getEpochSecond(), expiresAt.getEpochSecond());

        Jwt jwt = decoder.decode(token);

        assertEquals(token, jwt.getTokenValue());
        assertEquals(issuedAt, jwt.getIssuedAt());
        assertEquals(expiresAt, jwt.getExpiresAt());
        assertEquals("user-123", jwt.getSubject());
    }

    @Test
    @DisplayName("TC09 - Từ chối chuỗi JWT sai định dạng")
    void decode_malformedJwt_throwsRuntimeException() {
        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> decoder.decode("this-is-not-a-jwt")
        );

        assertEquals("Invalid JWT token", exception.getMessage());
        assertTrue(exception.getCause() instanceof java.text.ParseException);
    }

    private String createJwt(long issuedAt, long expiresAt) {
        String header = base64Url("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");
        String payload = base64Url("{\"sub\":\"user-123\",\"iat\":" + issuedAt
                + ",\"exp\":" + expiresAt + "}");
        // Decoder hiện tại chỉ parse JWT, không xác minh chữ ký mật mã.
        return header + "." + payload + "." + base64Url("test-signature");
    }

    private String base64Url(String value) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }
}
