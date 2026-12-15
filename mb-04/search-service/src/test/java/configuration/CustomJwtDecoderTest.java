package com.meal.search.configuration;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class CustomJwtDecoderTest {

    private final CustomJwtDecoder decoder = new CustomJwtDecoder();

    @Test
    void decode_validJwt_returnsJwtWithClaimsAndTimes() throws Exception {
        Instant issuedAt = Instant.parse("2026-01-01T10:00:00Z");
        Instant expiresAt = issuedAt.plusSeconds(3600);
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject("user-1")
                .issueTime(Date.from(issuedAt))
                .expirationTime(Date.from(expiresAt))
                .claim("scope", "ROLE_USER")
                .build();
        SignedJWT signedJWT = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        signedJWT.sign(new MACSigner("01234567890123456789012345678901"));

        Jwt result = decoder.decode(signedJWT.serialize());

        assertEquals("user-1", result.getSubject());
        assertEquals(issuedAt, result.getIssuedAt());
        assertEquals(expiresAt, result.getExpiresAt());
        assertEquals("ROLE_USER", result.getClaimAsString("scope"));
    }

    @Test
    void decode_malformedToken_throwsRuntimeException() {
        assertThrows(RuntimeException.class, () -> decoder.decode("not-a-jwt"));
    }
}
