package com.meal.product.configuration;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

public class CustomJwtDecodeTest {

    private final CustomJwtDecode customJwtDecode = new CustomJwtDecode();

    @Test
    @DisplayName("decode - Giải mã thành công token JWT hợp lệ")
    void decode_validToken_success() throws Exception {
        byte[] secret = "01234567890123456789012345678901".getBytes();
        JWTClaimsSet claimsSet = new JWTClaimsSet.Builder()
                .subject("user-123")
                .issueTime(Date.from(Instant.now()))
                .expirationTime(Date.from(Instant.now().plusSeconds(3600)))
                .claim("scope", "ROLE_ADMIN")
                .build();

        SignedJWT signedJWT = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claimsSet);
        signedJWT.sign(new MACSigner(secret));

        Jwt jwt = customJwtDecode.decode(signedJWT.serialize());

        assertNotNull(jwt);
        assertEquals("user-123", jwt.getSubject());
        assertEquals("ROLE_ADMIN", jwt.getClaimAsString("scope"));
    }

    @Test
    @DisplayName("decode - Token sai định dạng ném RuntimeException")
    void decode_invalidToken_throwsException() {
        assertThrows(RuntimeException.class, () -> customJwtDecode.decode("invalid.jwt.token"));
    }
}
