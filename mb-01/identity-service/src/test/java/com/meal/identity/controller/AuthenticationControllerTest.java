
package com.meal.identity.controller;

import com.meal.identity.dto.request.*;
import com.meal.identity.dto.response.AuthenticationResponse;
import com.meal.identity.dto.response.IntrospectResponse;
import com.meal.identity.dto.response.ResetPasswordResponse;
import com.meal.identity.service.AuthenticationService;
import com.meal.identity.service.PasswordResetService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthenticationControllerTest {

    @Mock
    AuthenticationService authenticationService;

    @Mock
    PasswordResetService passwordResetService;

    @InjectMocks
    AuthenticationController controller;

    @Test
    void authenticate_ShouldReturnAuthenticationResponse() {
        AuthenticationRequest request = mock(AuthenticationRequest.class);
        AuthenticationResponse expected = mock(AuthenticationResponse.class);

        when(authenticationService.authenticate(request)).thenReturn(expected);

        var response = controller.authenticate(request);

        assertSame(expected, response.getResults());
        verify(authenticationService).authenticate(request);
    }

    @Test
    void introspect_ShouldReturnIntrospectResponse() {
        IntrospectRequest request = mock(IntrospectRequest.class);
        IntrospectResponse expected = mock(IntrospectResponse.class);

        when(authenticationService.introspect(request)).thenReturn(expected);

        var response = controller.introspect(request);

        assertSame(expected, response.getResults());
        verify(authenticationService).introspect(request);
    }

    @Test
    void logout_ShouldReturnSuccessMessage() {
        LogoutRequest request = mock(LogoutRequest.class);

        var response = controller.logout(request);

        assertEquals("logout success", response.getMessage());
        verify(authenticationService).logout(request);
    }

    @Test
    void refreshToken_ShouldReturnAuthenticationResponse() throws Exception {
        RefreshRequest request = mock(RefreshRequest.class);
        AuthenticationResponse expected = mock(AuthenticationResponse.class);

        when(authenticationService.refreshToken(request)).thenReturn(expected);

        var response = controller.refreshToken(request);

        assertSame(expected, response.getResults());
        verify(authenticationService).refreshToken(request);
    }

    @Test
    void outboundIdentityClient_ShouldReturnAuthenticationResponse() {
        String code = "oauth-code";
        AuthenticationResponse expected = mock(AuthenticationResponse.class);

        when(authenticationService.outboundAuthenticate(code)).thenReturn(expected);

        var response = controller.outboundIdentityClient(code);

        assertSame(expected, response.getResults());
        verify(authenticationService).outboundAuthenticate(code);
    }

    @Test
    void forgotPassword_ShouldReturnSuccessMessage() {
        ForgotPasswordRequest request = mock(ForgotPasswordRequest.class);

        var response = controller.forgotPassword(request);

        assertEquals("If the email exists, an OTP has been sent", response.getMessage());
        verify(passwordResetService).forgotPassword(request);
    }

    @Test
    void verifyOtp_ShouldReturnResetToken() {
        VerifyOtpRequest request = mock(VerifyOtpRequest.class);
        String expectedToken = "reset-token";

        when(passwordResetService.verifyOtp(request)).thenReturn(expectedToken);

        var response = controller.verifyOtp(request);

        assertEquals(expectedToken, response.getResults().getResetToken());
        verify(passwordResetService).verifyOtp(request);
    }

    @Test
    void resetPassword_ShouldReturnSuccessMessage() {
        ResetPasswordRequest request = mock(ResetPasswordRequest.class);

        var response = controller.resetPassword(request);

        assertEquals("Password reset successfully", response.getMessage());
        verify(passwordResetService).resetPassword(request);
    }
}
