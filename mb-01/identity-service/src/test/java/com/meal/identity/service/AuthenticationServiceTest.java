
package com.meal.identity.service;

import com.meal.identity.dto.request.AuthenticationRequest;
import com.meal.identity.dto.request.IntrospectRequest;
import com.meal.identity.dto.request.LogoutRequest;
import com.meal.identity.dto.request.RefreshRequest;
import com.meal.identity.dto.response.AuthenticationResponse;
import com.meal.identity.entity.InvalidateToken;
import com.meal.identity.entity.User;
import com.meal.identity.exception.AppException;
import com.meal.identity.exception.TooManyAttemptsException;
import com.meal.identity.repository.InvalidateTokenRepository;
import com.meal.identity.repository.RoleRepository;
import com.meal.identity.repository.UserRepository;
import com.meal.identity.repository.httpclient.OutboundIdentityClient;
import com.meal.identity.repository.httpclient.OutboundUserClient;
import com.meal.identity.repository.httpclient.ProfileClient;
import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Date;
import java.util.HashSet;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

    private static final String SIGN_KEY = "12345678901234567890123456789012";

    private static final int VALID_DURATION = 3600;
    private static final int REFRESH_DURATION = 86400;

    @Mock
    PasswordEncoder passwordEncoder;

    @Mock
    UserRepository userRepository;

    @Mock
    InvalidateTokenRepository invalidateTokenRepository;

    @Mock
    OutboundIdentityClient outboundIdentityClient;

    @Mock
    OutboundUserClient outboundUserClient;

    @Mock
    ProfileClient profileClient;

    @Mock
    RoleRepository roleRepository;

    @Mock
    LoginAttemptService loginAttemptService;

    @InjectMocks
    AuthenticationService authenticationService;

    private User user;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(
                authenticationService, "SIGN_KEY", SIGN_KEY);

        ReflectionTestUtils.setField(
                authenticationService, "VALIDATION_DURATION", VALID_DURATION);

        ReflectionTestUtils.setField(
                authenticationService, "REFRESHABLE_DURATION", REFRESH_DURATION);

        ReflectionTestUtils.setField(
                authenticationService, "dummyPasswordHash", "dummy-hash");

        user = User.builder()
                .id("user-01")
                .username("huumod")
                .email("huu@gmail.com")
                .password("encoded-password")
                .roles(new HashSet<>())
                .build();
    }

    // ==================== AUTHENTICATE ====================

    @Test
    void authenticate_WithEmail_ShouldReturnToken() {
        AuthenticationRequest request = AuthenticationRequest.builder()
                .username("huu@gmail.com")
                .password("123456")
                .build();

        when(loginAttemptService.getLockRemainingSeconds("huu@gmail.com"))
                .thenReturn(0L);

        when(userRepository.findByEmail("huu@gmail.com"))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches("123456", "encoded-password"))
                .thenReturn(true);

        AuthenticationResponse response =
                authenticationService.authenticate(request);

        assertNotNull(response);
        assertTrue(response.isAuthenticated());
        assertNotNull(response.getToken());

        verify(loginAttemptService).recordSuccess("huu@gmail.com");
        verify(loginAttemptService, never()).recordFailure(anyString());
    }

    @Test
    void authenticate_WithUsername_ShouldReturnToken() {
        AuthenticationRequest request = AuthenticationRequest.builder()
                .username("huumod")
                .password("123456")
                .build();

        when(loginAttemptService.getLockRemainingSeconds("huumod"))
                .thenReturn(0L);

        when(userRepository.findByUsername("huumod"))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches("123456", "encoded-password"))
                .thenReturn(true);

        AuthenticationResponse response =
                authenticationService.authenticate(request);

        assertNotNull(response);
        assertTrue(response.isAuthenticated());

        verify(userRepository).findByUsername("huumod");
        verify(loginAttemptService).recordSuccess("huumod");
    }

    @Test
    void authenticate_WithWrongPassword_ShouldThrowException() {
        AuthenticationRequest request = AuthenticationRequest.builder()
                .username("huumod")
                .password("wrong-password")
                .build();

        when(loginAttemptService.getLockRemainingSeconds("huumod"))
                .thenReturn(0L);

        when(userRepository.findByUsername("huumod"))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches("wrong-password", "encoded-password"))
                .thenReturn(false);

        assertThrows(
                AppException.class,
                () -> authenticationService.authenticate(request)
        );

        verify(loginAttemptService).recordFailure("huumod");
        verify(loginAttemptService, never()).recordSuccess(anyString());
    }

    @Test
    void authenticate_WithNonExistingUser_ShouldUseDummyPassword() {
        AuthenticationRequest request = AuthenticationRequest.builder()
                .username("unknown")
                .password("123456")
                .build();

        when(loginAttemptService.getLockRemainingSeconds("unknown"))
                .thenReturn(0L);

        when(userRepository.findByUsername("unknown"))
                .thenReturn(Optional.empty());

        when(passwordEncoder.matches("123456", "dummy-hash"))
                .thenReturn(false);

        assertThrows(
                AppException.class,
                () -> authenticationService.authenticate(request)
        );

        verify(passwordEncoder).matches("123456", "dummy-hash");
        verify(loginAttemptService).recordFailure("unknown");
    }

    @Test
    void authenticate_WhenAccountLocked_ShouldThrowException() {
        AuthenticationRequest request = AuthenticationRequest.builder()
                .username("huumod")
                .password("123456")
                .build();

        when(loginAttemptService.getLockRemainingSeconds("huumod"))
                .thenReturn(120L);

        assertThrows(
                TooManyAttemptsException.class,
                () -> authenticationService.authenticate(request)
        );

        verifyNoInteractions(userRepository, passwordEncoder);
        verify(loginAttemptService, never()).recordFailure(anyString());
    }

    // ==================== GENERATE TOKEN ====================

    @Test
    void generateToken_ShouldReturnValidJwt() throws Exception {
        when(invalidateTokenRepository.existsById(anyString()))
                .thenReturn(false);

        String token = authenticationService.generateToken(user);

        assertNotNull(token);

        SignedJWT signedJWT = authenticationService.verifyToken(token, false);

        JWTClaimsSet claims = signedJWT.getJWTClaimsSet();

        assertEquals("user-01", claims.getSubject());
        assertEquals("huumod.com", claims.getIssuer());
        assertNotNull(claims.getJWTID());
        assertNotNull(claims.getIssueTime());
        assertTrue(claims.getExpirationTime().after(new Date()));
        assertEquals("", claims.getStringClaim("scope"));
    }

    @Test
    void generateToken_ShouldCreateUniqueJwtId() {
        String token1 = authenticationService.generateToken(user);
        String token2 = authenticationService.generateToken(user);

        assertNotEquals(
                getJwtId(token1),
                getJwtId(token2)
        );
    }

    // ==================== VERIFY TOKEN ====================

    @Test
    void verifyToken_WithValidToken_ShouldReturnSignedJWT() throws Exception {
        String token = authenticationService.generateToken(user);

        when(invalidateTokenRepository.existsById(anyString()))
                .thenReturn(false);

        SignedJWT result = authenticationService.verifyToken(token, false);

        assertNotNull(result);
        assertEquals("user-01", result.getJWTClaimsSet().getSubject());
    }

    @Test
    void verifyToken_WithInvalidSignature_ShouldThrowException() throws Exception {
        String token = createToken(
                "abcdef0123456789abcdef0123456789",
                new Date(),
                new Date(System.currentTimeMillis() + 60000)
        );

        assertThrows(
                Exception.class,
                () -> authenticationService.verifyToken(token, false)
        );
    }

    @Test
    void verifyToken_WithExpiredToken_ShouldThrowException() throws Exception {
        String token = createToken(
                SIGN_KEY,
                new Date(System.currentTimeMillis() - 120000),
                new Date(System.currentTimeMillis() - 60000)
        );

        assertThrows(
                AppException.class,
                () -> authenticationService.verifyToken(token, false)
        );
    }

    @Test
    void verifyToken_WithInvalidatedToken_ShouldThrowException() throws Exception {
        String token = authenticationService.generateToken(user);
        String jti = getJwtId(token);

        when(invalidateTokenRepository.existsById(jti))
                .thenReturn(true);

        assertThrows(
                AppException.class,
                () -> authenticationService.verifyToken(token, false)
        );
    }

    @Test
    void verifyToken_WithExpiredRefreshDuration_ShouldThrowException() throws Exception {
        String token = createToken(
                SIGN_KEY,
                new Date(System.currentTimeMillis() - REFRESH_DURATION * 1000L - 60000),
                new Date(System.currentTimeMillis() + 60000)
        );

        assertThrows(
                AppException.class,
                () -> authenticationService.verifyToken(token, true)
        );
    }

    @Test
    void verifyToken_WithValidRefreshDuration_ShouldReturnSignedJWT() throws Exception {
        String token = authenticationService.generateToken(user);

        when(invalidateTokenRepository.existsById(anyString()))
                .thenReturn(false);

        SignedJWT result = authenticationService.verifyToken(token, true);

        assertNotNull(result);
    }

    // ==================== INTROSPECT ====================

    @Test
    void introspect_WithValidToken_ShouldReturnTrue() {
        String token = authenticationService.generateToken(user);

        when(invalidateTokenRepository.existsById(anyString()))
                .thenReturn(false);

        IntrospectRequest request = IntrospectRequest.builder()
                .token(token)
                .build();

        var response = authenticationService.introspect(request);

        assertTrue(response.isValid());
    }

    @Test
    void introspect_WithInvalidToken_ShouldReturnFalse() {
        IntrospectRequest request = IntrospectRequest.builder()
                .token("invalid-token")
                .build();

        var response = authenticationService.introspect(request);

        assertFalse(response.isValid());
    }

    @Test
    void introspect_WithInvalidatedToken_ShouldReturnFalse() {
        String token = authenticationService.generateToken(user);

        when(invalidateTokenRepository.existsById(anyString()))
                .thenReturn(true);

        IntrospectRequest request = IntrospectRequest.builder()
                .token(token)
                .build();

        var response = authenticationService.introspect(request);

        assertFalse(response.isValid());
    }

    // ==================== REFRESH TOKEN ====================

    @Test
    void refreshToken_WithValidToken_ShouldReturnNewToken() throws Exception {
        String oldToken = authenticationService.generateToken(user);

        when(invalidateTokenRepository.existsById(anyString()))
                .thenReturn(false);

        when(userRepository.findById("user-01"))
                .thenReturn(Optional.of(user));

        RefreshRequest request = RefreshRequest.builder()
                .token(oldToken)
                .build();

        AuthenticationResponse response =
                authenticationService.refreshToken(request);

        assertNotNull(response);
        assertTrue(response.isAuthenticated());
        assertNotNull(response.getToken());
        assertNotEquals(oldToken, response.getToken());

        verify(invalidateTokenRepository).save(any(InvalidateToken.class));
    }

    @Test
    void refreshToken_WithNonExistingUser_ShouldThrowException() {
        String oldToken = authenticationService.generateToken(user);

        when(invalidateTokenRepository.existsById(anyString()))
                .thenReturn(false);

        when(userRepository.findById("user-01"))
                .thenReturn(Optional.empty());

        RefreshRequest request = RefreshRequest.builder()
                .token(oldToken)
                .build();

        assertThrows(
                AppException.class,
                () -> authenticationService.refreshToken(request)
        );

        verify(invalidateTokenRepository).save(any(InvalidateToken.class));
    }

    @Test
    void refreshToken_WithInvalidToken_ShouldThrowException() {
        RefreshRequest request = RefreshRequest.builder()
                .token("invalid-token")
                .build();

        assertThrows(
                Exception.class,
                () -> authenticationService.refreshToken(request)
        );

        verify(invalidateTokenRepository, never()).save(any());
    }

    // ==================== LOGOUT ====================

    @Test
    void logout_WithValidToken_ShouldInvalidateToken() {
        String token = authenticationService.generateToken(user);

        when(invalidateTokenRepository.existsById(anyString()))
                .thenReturn(false);

        LogoutRequest request = LogoutRequest.builder()
                .token(token)
                .build();

        assertDoesNotThrow(() -> authenticationService.logout(request));

        ArgumentCaptor<InvalidateToken> captor =
                ArgumentCaptor.forClass(InvalidateToken.class);

        verify(invalidateTokenRepository).save(captor.capture());

        assertEquals(
                getJwtId(token),
                captor.getValue().getToken()
        );

        assertNotNull(captor.getValue().getExpireTime());
    }

    @Test
    void logout_WithInvalidToken_ShouldThrowUnauthenticated() {
        LogoutRequest request = LogoutRequest.builder()
                .token("invalid-token")
                .build();

        assertThrows(
                AppException.class,
                () -> authenticationService.logout(request)
        );

        verify(invalidateTokenRepository, never()).save(any());
    }

    @Test
    void logout_WithAlreadyInvalidatedToken_ShouldThrowException() {
        String token = authenticationService.generateToken(user);

        when(invalidateTokenRepository.existsById(anyString()))
                .thenReturn(true);

        LogoutRequest request = LogoutRequest.builder()
                .token(token)
                .build();

        assertThrows(
                AppException.class,
                () -> authenticationService.logout(request)
        );

        verify(invalidateTokenRepository, never()).save(any());
    }

    // ==================== HELPERS ====================

    private String getJwtId(String token) {
        try {
            return SignedJWT.parse(token).getJWTClaimsSet().getJWTID();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private String createToken(
            String secret,
            Date issueTime,
            Date expirationTime
    ) throws JOSEException {

        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject("user-01")
                .issuer("huumod.com")
                .issueTime(issueTime)
                .expirationTime(expirationTime)
                .jwtID(UUID.randomUUID().toString())
                .claim("scope", "")
                .build();

        JWSObject jwsObject = new JWSObject(
                new JWSHeader(JWSAlgorithm.HS256),
                new Payload(claims.toJSONObject())
        );

        jwsObject.sign(new MACSigner(secret.getBytes()));

        return jwsObject.serialize();
    }
}
