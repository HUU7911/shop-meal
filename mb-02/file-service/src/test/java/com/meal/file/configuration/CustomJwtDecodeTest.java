package com.meal.file.configuration;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSSigner;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

public class CustomJwtDecodeTest {

    private CustomJwtDecode customJwtDecode;

    @BeforeEach
    void setUp() {
        customJwtDecode = new CustomJwtDecode();
    }

    @Test
    @DisplayName("decode - Giải mã JWT hợp lệ thành công")
    void decode_validToken_success() throws Exception {
        Instant now = Instant.now().minusSeconds(10);
        Instant exp = now.plusSeconds(3600);

        JWTClaimsSet claimsSet = new JWTClaimsSet.Builder()
                .subject("user-123")
                .claim("scope", "ROLE_USER")
                .issueTime(Date.from(now))
                .expirationTime(Date.from(exp))
                .build();

        byte[] secret = new byte[32];
        JWSSigner signer = new MACSigner(secret);
        SignedJWT signedJWT = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claimsSet);
        signedJWT.sign(signer);
        String token = signedJWT.serialize();

        Jwt jwt = customJwtDecode.decode(token);

        assertNotNull(jwt);
        assertEquals(token, jwt.getTokenValue());
        assertEquals("user-123", jwt.getSubject());
        assertNotNull(jwt.getIssuedAt());
        assertNotNull(jwt.getExpiresAt());
    }

    @Test
    @DisplayName("decode - Token sai định dạng ném RuntimeException")
    void decode_invalidToken_throwsException() {
        assertThrows(RuntimeException.class, () -> customJwtDecode.decode("invalid.jwt.token"));
    }
}
