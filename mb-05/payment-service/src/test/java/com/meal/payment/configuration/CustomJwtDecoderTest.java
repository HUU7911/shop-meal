
package com.meal.payment.configuration;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class CustomJwtDecoderTest {

    private CustomJwtDecoder customJwtDecoder;

    private static final String SECRET =
            "01234567890123456789012345678901";

    @BeforeEach
    void setUp() {
        customJwtDecoder = new CustomJwtDecoder();
    }

    // 1. Decode JWT thành công
    @Test
    void decode_ShouldReturnJwt_WhenTokenIsValid() throws Exception {

        String token = createValidToken();

        Jwt jwt = customJwtDecoder.decode(token);

        assertNotNull(jwt);
        assertEquals(token, jwt.getTokenValue());
    }

    // 2. Kiểm tra thời gian phát hành
    @Test
    void decode_ShouldReturnCorrectIssuedAt_WhenTokenIsValid()
            throws Exception {

        String token = createValidToken();

        Jwt jwt = customJwtDecoder.decode(token);

        assertNotNull(jwt.getIssuedAt());
        assertEquals(
                Instant.now().minusSeconds(300).getEpochSecond(),
                jwt.getIssuedAt().getEpochSecond()
        );
    }

    // 3. Kiểm tra thời gian hết hạn
    @Test
    void decode_ShouldReturnCorrectExpiresAt_WhenTokenIsValid()
            throws Exception {

        String token = createValidToken();

        Jwt jwt = customJwtDecoder.decode(token);

        assertNotNull(jwt.getExpiresAt());
        assertEquals(
                Instant.now().plusSeconds(3600).getEpochSecond(),
                jwt.getExpiresAt().getEpochSecond()
        );
    }

    // 4. Kiểm tra dữ liệu Claims
    @Test
    void decode_ShouldReturnCorrectClaims_WhenTokenIsValid()
            throws Exception {

        String token = createValidToken();

        Jwt jwt = customJwtDecoder.decode(token);

        assertEquals("user123", jwt.getSubject());
        assertEquals("user123", jwt.getClaimAsString("sub"));
        assertEquals("payment-service", jwt.getClaimAsString("audience"));
    }

    // 5. Kiểm tra JWT Header
    @Test
    void decode_ShouldReturnCorrectHeader_WhenTokenIsValid()
            throws Exception {

        String token = createValidToken();

        Jwt jwt = customJwtDecoder.decode(token);

        assertNotNull(jwt.getHeaders());
        assertEquals("HS256", jwt.getHeaders().get("alg"));
    }

    // 6. Token sai định dạng
    @Test
    void decode_ShouldThrowRuntimeException_WhenTokenIsInvalid() {

        String invalidToken = "this-is-not-a-valid-jwt";

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> customJwtDecoder.decode(invalidToken)
        );

        assertEquals("Invalid JWT token", exception.getMessage());
        assertNotNull(exception.getCause());
    }

    // Hàm tạo JWT hợp lệ để phục vụ Unit Test
    private String createValidToken() throws Exception {

        Instant now = Instant.now();

        JWTClaimsSet claimsSet = new JWTClaimsSet.Builder()
                .subject("user123")
                .issueTime(Date.from(now.minusSeconds(300)))
                .expirationTime(Date.from(now.plusSeconds(3600)))
                .claim("audience", "payment-service")
                .build();

        SignedJWT signedJWT = new SignedJWT(
                new JWSHeader(JWSAlgorithm.HS256),
                claimsSet
        );

        signedJWT.sign(new MACSigner(SECRET));

        return signedJWT.serialize();
    }
}
