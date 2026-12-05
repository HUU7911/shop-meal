package com.meal.identity.service;

import com.meal.identity.dto.request.IntrospectRequest;
import com.meal.identity.dto.response.ExchangeTokenResponse;
import com.meal.identity.dto.response.OutboundUserResponse;
import com.meal.identity.entity.Permission;
import com.meal.identity.entity.Role;
import com.meal.identity.entity.User;
import com.meal.identity.repository.InvalidateTokenRepository;
import com.meal.identity.repository.RoleRepository;
import com.meal.identity.repository.UserRepository;
import com.meal.identity.repository.httpclient.OutboundIdentityClient;
import com.meal.identity.repository.httpclient.OutboundUserClient;
import com.meal.identity.repository.httpclient.ProfileClient;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceAdditionalTest {
    private static final String SIGN_KEY = "12345678901234567890123456789012";
    @Mock PasswordEncoder passwordEncoder;
    @Mock UserRepository userRepository;
    @Mock InvalidateTokenRepository invalidateTokenRepository;
    @Mock OutboundIdentityClient outboundIdentityClient;
    @Mock OutboundUserClient outboundUserClient;
    @Mock ProfileClient profileClient;
    @Mock RoleRepository roleRepository;
    @Mock LoginAttemptService loginAttemptService;
    @InjectMocks AuthenticationService service;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "SIGN_KEY", SIGN_KEY);
        ReflectionTestUtils.setField(service, "VALIDATION_DURATION", 3600);
        ReflectionTestUtils.setField(service, "REFRESHABLE_DURATION", 86400);
        ReflectionTestUtils.setField(service, "CLIENT_ID", "client-id");
        ReflectionTestUtils.setField(service, "CLIENT_SECRET", "client-secret");
        ReflectionTestUtils.setField(service, "REDIRECT_URI", "http://localhost/callback");
        lenient().when(invalidateTokenRepository.existsById(anyString())).thenReturn(false);
    }

    private void mockOAuth(String email) {
        when(outboundIdentityClient.token(any())).thenReturn(
                ExchangeTokenResponse.builder().accessToken("access-token").build());
        when(outboundUserClient.getUserInfo("json", "access-token")).thenReturn(
                OutboundUserResponse.builder().email(email).name("oauth-user")
                        .familyName("Family").givenName("Given").picture("avatar-url").build());
    }

    @Test
    void initDummyPasswordHash_ShouldEncodeDefaultPassword() {
        when(passwordEncoder.encode("not-a-real-password")).thenReturn("dummy-encoded");
        ReflectionTestUtils.invokeMethod(service, "initDummyPasswordHash");
        assertEquals("dummy-encoded", ReflectionTestUtils.getField(service, "dummyPasswordHash"));
    }

    @Test
    void outboundAuthenticate_WithExistingUser_ShouldReturnTokenWithoutCreatingProfile() {
        User user = User.builder().id("u1").username("existing").email("user@example.com")
                .roles(new HashSet<>()).build();
        mockOAuth("user@example.com");
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));

        var response = service.outboundAuthenticate("oauth-code");

        assertTrue(response.isAuthenticated());
        assertNotNull(response.getToken());
        verify(userRepository, never()).save(any());
        verifyNoInteractions(profileClient);
    }

    @Test
    void outboundAuthenticate_WithNewUserAndDefaultRole_ShouldCreateUserAndProfile() {
        Role role = Role.builder().name("USER").build();
        User saved = User.builder().id("new-user").username("oauth-user")
                .email("user@example.com").firstName("Family").lastName("Given")
                .roles(new HashSet<>(Set.of(role))).build();
        mockOAuth("user@example.com");
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.empty());
        when(roleRepository.findById("USER")).thenReturn(Optional.of(role));
        when(passwordEncoder.encode("Family")).thenReturn("encoded-family");
        when(userRepository.save(any(User.class))).thenReturn(saved);

        var response = service.outboundAuthenticate("oauth-code");

        assertTrue(response.isAuthenticated());
        assertNotNull(response.getToken());
        verify(profileClient).create(argThat(profile ->
                "new-user".equals(profile.getUserId())
                        && "oauth-user".equals(profile.getUsername())
                        && "user@example.com".equals(profile.getEmail())
                        && "avatar-url".equals(profile.getAvatar())));
    }

    @Test
    void outboundAuthenticate_WhenDefaultRoleMissing_ShouldStillCreateUser() {
        User saved = User.builder().id("new-user").username("oauth-user")
                .email("user@example.com").roles(new HashSet<>()).build();
        mockOAuth("user@example.com");
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.empty());
        when(roleRepository.findById("USER")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("Family")).thenReturn("encoded-family");
        when(userRepository.save(any(User.class))).thenReturn(saved);

        var response = service.outboundAuthenticate("oauth-code");

        assertTrue(response.isAuthenticated());
        verify(userRepository).save(argThat(created -> created.getRoles().isEmpty()));
        verify(profileClient).create(any());
    }

    @Test
    void outboundAuthenticate_WhenTokenExchangeFails_ShouldPropagateException() {
        when(outboundIdentityClient.token(any())).thenThrow(new RuntimeException("OAuth unavailable"));
        assertThrows(RuntimeException.class, () -> service.outboundAuthenticate("bad-code"));
        verifyNoInteractions(outboundUserClient, userRepository);
    }

    @Test
    void outboundAuthenticate_WhenUserInfoFails_ShouldPropagateException() {
        when(outboundIdentityClient.token(any())).thenReturn(
                ExchangeTokenResponse.builder().accessToken("access-token").build());
        when(outboundUserClient.getUserInfo("json", "access-token"))
                .thenThrow(new RuntimeException("User info unavailable"));
        assertThrows(RuntimeException.class, () -> service.outboundAuthenticate("code"));
        verifyNoInteractions(userRepository);
    }

    @Test
    void generateToken_WithRoleAndPermissions_ShouldPutAllAuthoritiesInScope() throws Exception {
        Permission read = Permission.builder().name("READ_PRODUCT").build();
        Permission write = Permission.builder().name("WRITE_PRODUCT").build();
        Role role = Role.builder().name("ADMIN").permissions(Set.of(read, write)).build();
        User user = User.builder().id("u1").roles(Set.of(role)).build();

        String token = service.generateToken(user);
        JWTClaimsSet claims = SignedJWT.parse(token).getJWTClaimsSet();

        String scope = claims.getStringClaim("scope");
        assertTrue(scope.contains("ROLE_ADMIN"));
        assertTrue(scope.contains("READ_PRODUCT"));
        assertTrue(scope.contains("WRITE_PRODUCT"));
    }

    @Test
    void generateToken_WithRoleWithoutPermissions_ShouldIncludeOnlyRole() throws Exception {
        Role role = Role.builder().name("USER").permissions(Collections.emptySet()).build();
        User user = User.builder().id("u1").roles(Set.of(role)).build();

        String token = service.generateToken(user);
        assertEquals("ROLE_USER", SignedJWT.parse(token).getJWTClaimsSet().getStringClaim("scope"));
    }

    @Test
    void generateToken_WithNullRoles_ShouldCreateEmptyScope() throws Exception {
        User user = User.builder().id("u1").roles(null).build();
        String token = service.generateToken(user);
        assertEquals("", SignedJWT.parse(token).getJWTClaimsSet().getStringClaim("scope"));
    }

    @Test
    void introspect_WithInvalidToken_ShouldReturnInvalid() {
        IntrospectRequest request = IntrospectRequest.builder()
                .token("invalid-token")
                .build();

        var response = service.introspect(request);

        assertFalse(response.isValid());
    }
}
