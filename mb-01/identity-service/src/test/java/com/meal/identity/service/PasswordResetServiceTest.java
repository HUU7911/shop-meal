
package com.meal.identity.service;

import com.meal.contract.event.NotificationEvent;
import com.meal.identity.dto.request.ForgotPasswordRequest;
import com.meal.identity.dto.request.ResetPasswordRequest;
import com.meal.identity.dto.request.VerifyOtpRequest;
import com.meal.identity.entity.User;
import com.meal.identity.exception.AppException;
import com.meal.identity.exception.ErrorCode;
import com.meal.identity.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Mock
    private KafkaTemplate<String, NotificationEvent> kafkaTemplate;

    @InjectMocks
    private PasswordResetService passwordResetService;

    private User user;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId("user-1");
        user.setPassword("old-password");

        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    private ForgotPasswordRequest forgotRequest(String email) {
        ForgotPasswordRequest request = new ForgotPasswordRequest();
        request.setEmail(email);
        return request;
    }

    private VerifyOtpRequest verifyRequest(String email, String otp) {
        VerifyOtpRequest request = new VerifyOtpRequest();
        request.setEmail(email);
        request.setOtp(otp);
        return request;
    }

    private ResetPasswordRequest resetRequest(String token, String password) {
        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setResetToken(token);
        request.setNewPassword(password);
        return request;
    }

    @Test
    void forgotPassword_WhenCooldownAcquiredAndUserExists_ShouldSendOtp() {
        when(valueOperations.setIfAbsent(anyString(), eq("1"), any(Duration.class)))
                .thenReturn(true);
        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.encode(anyString())).thenReturn("otp-hash");
        when(valueOperations.get("password-reset:user-token:user-1"))
                .thenReturn(null);
        when(kafkaTemplate.send(anyString(), anyString(), any(NotificationEvent.class)))
                .thenReturn(CompletableFuture.completedFuture(null));

        assertDoesNotThrow(() ->
                passwordResetService.forgotPassword(forgotRequest("user@example.com")));

        verify(valueOperations).setIfAbsent(
                eq("password-reset:cooldown:user@example.com"),
                eq("1"),
                any(Duration.class)
        );
        verify(userRepository).findByEmail("user@example.com");
        verify(passwordEncoder).encode(argThat(otp ->
                otp != null && otp.toString().matches("\\d{6}")));
        verify(valueOperations).set(
                eq("password-reset:otp:user@example.com"),
                eq("otp-hash"),
                any(Duration.class)
        );
        verify(redisTemplate).delete("password-reset:attempt:user@example.com");
        verify(kafkaTemplate).send(
                eq("password-reset-otp"),
                eq("user@example.com"),
                any(NotificationEvent.class)
        );
    }

    @Test
    void forgotPassword_WhenCooldownNotAcquired_ShouldReturnImmediately() {
        when(valueOperations.setIfAbsent(anyString(), eq("1"), any(Duration.class)))
                .thenReturn(false);

        passwordResetService.forgotPassword(forgotRequest("user@example.com"));

        verify(userRepository, never()).findByEmail(anyString());
        verify(kafkaTemplate, never()).send(
                anyString(),
                anyString(),
                any(NotificationEvent.class)
        );
    }

    @Test
    void forgotPassword_WhenCooldownIsNull_ShouldReturnImmediately() {
        when(valueOperations.setIfAbsent(anyString(), eq("1"), any(Duration.class)))
                .thenReturn(null);

        passwordResetService.forgotPassword(forgotRequest("user@example.com"));

        verify(userRepository, never()).findByEmail(anyString());
    }

    @Test
    void forgotPassword_WhenUserDoesNotExist_ShouldNotSendOtp() {
        when(valueOperations.setIfAbsent(anyString(), eq("1"), any(Duration.class)))
                .thenReturn(true);
        when(userRepository.findByEmail("missing@example.com"))
                .thenReturn(Optional.empty());

        passwordResetService.forgotPassword(forgotRequest("missing@example.com"));

        verify(userRepository).findByEmail("missing@example.com");
        verify(valueOperations, never()).set(
                startsWith("password-reset:otp:"),
                anyString(),
                any(Duration.class)
        );
        verify(kafkaTemplate, never()).send(
                anyString(),
                anyString(),
                any(NotificationEvent.class)
        );
    }

    @Test
    void forgotPassword_WhenOldResetTokenExists_ShouldRevokeOldToken() {
        when(valueOperations.setIfAbsent(anyString(), eq("1"), any(Duration.class)))
                .thenReturn(true);
        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.encode(anyString())).thenReturn("otp-hash");
        when(valueOperations.get("password-reset:user-token:user-1"))
                .thenReturn("old-token");
        when(kafkaTemplate.send(anyString(), anyString(), any(NotificationEvent.class)))
                .thenReturn(CompletableFuture.completedFuture(null));

        passwordResetService.forgotPassword(forgotRequest("user@example.com"));

        verify(redisTemplate).delete("password-reset:token:old-token");
        verify(redisTemplate).delete("password-reset:user-token:user-1");
    }

    @Test
    void forgotPassword_WhenKafkaSendFails_ShouldDeleteOtp() {
        when(valueOperations.setIfAbsent(anyString(), eq("1"), any(Duration.class)))
                .thenReturn(true);
        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.encode(anyString())).thenReturn("otp-hash");
        when(valueOperations.get("password-reset:user-token:user-1"))
                .thenReturn(null);

        CompletableFuture<SendResult<String, NotificationEvent>> failedFuture =
                new CompletableFuture<>();
        failedFuture.completeExceptionally(new RuntimeException("Kafka unavailable"));

        when(kafkaTemplate.send(anyString(), anyString(), any(NotificationEvent.class)))
                .thenReturn(failedFuture);

        passwordResetService.forgotPassword(forgotRequest("user@example.com"));

        verify(redisTemplate).delete("password-reset:otp:user@example.com");
    }

    @Test
    void forgotPassword_ShouldPublishCorrectNotificationEvent() {
        when(valueOperations.setIfAbsent(anyString(), eq("1"), any(Duration.class)))
                .thenReturn(true);
        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.encode(anyString())).thenReturn("otp-hash");
        when(valueOperations.get("password-reset:user-token:user-1"))
                .thenReturn(null);
        when(kafkaTemplate.send(anyString(), anyString(), any(NotificationEvent.class)))
                .thenReturn(CompletableFuture.completedFuture(null));

        passwordResetService.forgotPassword(forgotRequest("user@example.com"));

        ArgumentCaptor<NotificationEvent> captor =
                ArgumentCaptor.forClass(NotificationEvent.class);

        verify(kafkaTemplate).send(
                eq("password-reset-otp"),
                eq("user@example.com"),
                captor.capture()
        );

        NotificationEvent event = captor.getValue();
        assertEquals("EMAIL", event.getChannel());
        assertEquals("user@example.com", event.getRecipient());
        assertEquals("Reset Password", event.getSubject());
        assertTrue(event.getBody().matches("Otp: \\d{6}"));
    }

    @Test
    void verifyOtp_WhenOtpDoesNotExist_ShouldThrowOtpExpired() {
        when(valueOperations.get("password-reset:otp:user@example.com"))
                .thenReturn(null);

        AppException exception = assertThrows(
                AppException.class,
                () -> passwordResetService.verifyOtp(
                        verifyRequest("user@example.com", "123456"))
        );

        assertEquals(ErrorCode.OTP_EXPIRED, exception.getErrorCode());
        verify(valueOperations, never()).increment(anyString());
    }

    @Test
    void verifyOtp_WhenOtpHashIsBlank_ShouldThrowOtpExpired() {
        when(valueOperations.get("password-reset:otp:user@example.com"))
                .thenReturn(" ");

        AppException exception = assertThrows(
                AppException.class,
                () -> passwordResetService.verifyOtp(
                        verifyRequest("user@example.com", "123456"))
        );

        assertEquals(ErrorCode.OTP_EXPIRED, exception.getErrorCode());
    }

    @Test
    void verifyOtp_WhenOtpIsInvalid_ShouldThrowInvalidOtp() {
        when(valueOperations.get("password-reset:otp:user@example.com"))
                .thenReturn("otp-hash");
        when(valueOperations.increment("password-reset:attempt:user@example.com"))
                .thenReturn(1L);
        when(passwordEncoder.matches("111111", "otp-hash"))
                .thenReturn(false);

        AppException exception = assertThrows(
                AppException.class,
                () -> passwordResetService.verifyOtp(
                        verifyRequest("user@example.com", "111111"))
        );

        assertEquals(ErrorCode.INVALID_OTP, exception.getErrorCode());
        verify(redisTemplate).expire(
                "password-reset:attempt:user@example.com",
                Duration.ofMinutes(5)
        );
        verify(redisTemplate, never()).delete("password-reset:otp:user@example.com");
    }

    @Test
    void verifyOtp_WhenAttemptsExceedMaximum_ShouldDeleteOtpAndAttempts() {
        when(valueOperations.get("password-reset:otp:user@example.com"))
                .thenReturn("otp-hash");
        when(valueOperations.increment("password-reset:attempt:user@example.com"))
                .thenReturn(6L);

        AppException exception = assertThrows(
                AppException.class,
                () -> passwordResetService.verifyOtp(
                        verifyRequest("user@example.com", "123456"))
        );

        assertEquals(ErrorCode.TOO_MANY_ATTEMPTS, exception.getErrorCode());
        verify(redisTemplate).delete("password-reset:otp:user@example.com");
        verify(redisTemplate).delete("password-reset:attempt:user@example.com");
        verify(passwordEncoder, never()).matches(anyString(), anyString());
    }

    @Test
    void verifyOtp_WhenAttemptCountIsNull_ShouldContinueVerification() {
        when(valueOperations.get("password-reset:otp:user@example.com"))
                .thenReturn("otp-hash");
        when(valueOperations.increment("password-reset:attempt:user@example.com"))
                .thenReturn(null);
        when(passwordEncoder.matches("123456", "otp-hash"))
                .thenReturn(true);
        when(redisTemplate.delete("password-reset:otp:user@example.com"))
                .thenReturn(true);
        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));
        when(valueOperations.get("password-reset:user-token:user-1"))
                .thenReturn(null);

        String token = passwordResetService.verifyOtp(
                verifyRequest("user@example.com", "123456")
        );

        assertNotNull(token);
        verify(redisTemplate, never()).expire(anyString(), any(Duration.class));
    }

    @Test
    void verifyOtp_WhenAttemptCountIsOne_ShouldSetAttemptExpiration() {
        when(valueOperations.get("password-reset:otp:user@example.com"))
                .thenReturn("otp-hash");
        when(valueOperations.increment("password-reset:attempt:user@example.com"))
                .thenReturn(1L);
        when(passwordEncoder.matches("123456", "otp-hash"))
                .thenReturn(true);
        when(redisTemplate.delete("password-reset:otp:user@example.com"))
                .thenReturn(true);
        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));
        when(valueOperations.get("password-reset:user-token:user-1"))
                .thenReturn(null);

        String token = passwordResetService.verifyOtp(
                verifyRequest("user@example.com", "123456")
        );

        assertNotNull(token);
        verify(redisTemplate).expire(
                "password-reset:attempt:user@example.com",
                Duration.ofMinutes(5)
        );
    }

    @Test
    void verifyOtp_WhenOtpCannotBeConsumed_ShouldThrowOtpExpired() {
        when(valueOperations.get("password-reset:otp:user@example.com"))
                .thenReturn("otp-hash");
        when(valueOperations.increment("password-reset:attempt:user@example.com"))
                .thenReturn(2L);
        when(passwordEncoder.matches("123456", "otp-hash"))
                .thenReturn(true);
        when(redisTemplate.delete("password-reset:otp:user@example.com"))
                .thenReturn(false);

        AppException exception = assertThrows(
                AppException.class,
                () -> passwordResetService.verifyOtp(
                        verifyRequest("user@example.com", "123456"))
        );

        assertEquals(ErrorCode.OTP_EXPIRED, exception.getErrorCode());
        verify(userRepository, never()).findByEmail(anyString());
    }

    @Test
    void verifyOtp_WhenUserDoesNotExist_ShouldThrowUserNotExist() {
        when(valueOperations.get("password-reset:otp:user@example.com"))
                .thenReturn("otp-hash");
        when(valueOperations.increment("password-reset:attempt:user@example.com"))
                .thenReturn(2L);
        when(passwordEncoder.matches("123456", "otp-hash"))
                .thenReturn(true);
        when(redisTemplate.delete("password-reset:otp:user@example.com"))
                .thenReturn(true);
        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.empty());

        AppException exception = assertThrows(
                AppException.class,
                () -> passwordResetService.verifyOtp(
                        verifyRequest("user@example.com", "123456"))
        );

        assertEquals(ErrorCode.USER_NOT_EXIST, exception.getErrorCode());
    }

    @Test
    void verifyOtp_WhenValidOtp_ShouldReturnResetToken() {
        when(valueOperations.get("password-reset:otp:user@example.com"))
                .thenReturn("otp-hash");
        when(valueOperations.increment("password-reset:attempt:user@example.com"))
                .thenReturn(2L);
        when(passwordEncoder.matches("123456", "otp-hash"))
                .thenReturn(true);
        when(redisTemplate.delete("password-reset:otp:user@example.com"))
                .thenReturn(true);
        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));
        when(valueOperations.get("password-reset:user-token:user-1"))
                .thenReturn(null);

        String token = passwordResetService.verifyOtp(
                verifyRequest("USER@EXAMPLE.COM", "123456")
        );

        assertNotNull(token);
        assertFalse(token.isBlank());

        verify(redisTemplate).delete("password-reset:attempt:user@example.com");
        verify(valueOperations).set(
                eq("password-reset:token:" + token),
                eq("user-1"),
                eq(Duration.ofMinutes(10))
        );
        verify(valueOperations).set(
                eq("password-reset:user-token:user-1"),
                eq(token),
                eq(Duration.ofMinutes(10))
        );
    }

    @Test
    void verifyOtp_WhenOldResetTokenExists_ShouldRevokeOldToken() {
        when(valueOperations.get("password-reset:otp:user@example.com"))
                .thenReturn("otp-hash");
        when(valueOperations.increment("password-reset:attempt:user@example.com"))
                .thenReturn(2L);
        when(passwordEncoder.matches("123456", "otp-hash"))
                .thenReturn(true);
        when(redisTemplate.delete("password-reset:otp:user@example.com"))
                .thenReturn(true);
        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));
        when(valueOperations.get("password-reset:user-token:user-1"))
                .thenReturn("old-token");

        String token = passwordResetService.verifyOtp(
                verifyRequest("user@example.com", "123456")
        );

        assertNotNull(token);
        verify(redisTemplate).delete("password-reset:token:old-token");
        verify(redisTemplate).delete("password-reset:user-token:user-1");
    }

    @Test
    void verifyOtp_ShouldNormalizeEmail() {
        when(valueOperations.get("password-reset:otp:user@example.com"))
                .thenReturn("otp-hash");
        when(valueOperations.increment("password-reset:attempt:user@example.com"))
                .thenReturn(2L);
        when(passwordEncoder.matches("123456", "otp-hash"))
                .thenReturn(true);
        when(redisTemplate.delete("password-reset:otp:user@example.com"))
                .thenReturn(true);
        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));
        when(valueOperations.get("password-reset:user-token:user-1"))
                .thenReturn(null);

        String token = passwordResetService.verifyOtp(
                verifyRequest(" USER@EXAMPLE.COM ", "123456")
        );

        assertNotNull(token);
        verify(valueOperations).get("password-reset:otp:user@example.com");
        verify(userRepository).findByEmail("user@example.com");
    }

    @Test
    void resetPassword_WhenTokenIsNull_ShouldThrowInvalidResetToken() {
        ResetPasswordRequest request = resetRequest(null, "new-password");

        AppException exception = assertThrows(
                AppException.class,
                () -> passwordResetService.resetPassword(request)
        );

        assertEquals(ErrorCode.INVALID_RESET_TOKEN, exception.getErrorCode());
        verify(userRepository, never()).findById(anyString());
    }

    @Test
    void resetPassword_WhenTokenIsBlank_ShouldThrowInvalidResetToken() {
        ResetPasswordRequest request = resetRequest(" ", "new-password");

        AppException exception = assertThrows(
                AppException.class,
                () -> passwordResetService.resetPassword(request)
        );

        assertEquals(ErrorCode.INVALID_RESET_TOKEN, exception.getErrorCode());
    }

    @Test
    void resetPassword_WhenTokenDoesNotExist_ShouldThrowInvalidResetToken() {
        when(valueOperations.getAndDelete("password-reset:token:invalid-token"))
                .thenReturn(null);

        AppException exception = assertThrows(
                AppException.class,
                () -> passwordResetService.resetPassword(
                        resetRequest("invalid-token", "new-password"))
        );

        assertEquals(ErrorCode.INVALID_RESET_TOKEN, exception.getErrorCode());
        verify(userRepository, never()).findById(anyString());
    }

    @Test
    void resetPassword_WhenUserDoesNotExist_ShouldThrowUserNotExist() {
        when(valueOperations.getAndDelete("password-reset:token:valid-token"))
                .thenReturn("missing-user");

        when(userRepository.findById("missing-user"))
                .thenReturn(Optional.empty());

        AppException exception = assertThrows(
                AppException.class,
                () -> passwordResetService.resetPassword(
                        resetRequest("valid-token", "new-password"))
        );

        assertEquals(ErrorCode.USER_NOT_EXIST, exception.getErrorCode());
        verify(redisTemplate).delete("password-reset:user-token:missing-user");
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void resetPassword_WhenTokenIsValid_ShouldUpdatePassword() {
        when(valueOperations.getAndDelete("password-reset:token:valid-token"))
                .thenReturn("user-1");
        when(userRepository.findById("user-1"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.encode("new-password"))
                .thenReturn("new-password-hash");

        passwordResetService.resetPassword(
                resetRequest("valid-token", "new-password")
        );

        assertEquals("new-password-hash", user.getPassword());
        verify(redisTemplate).delete("password-reset:user-token:user-1");
        verify(passwordEncoder).encode("new-password");
        verify(userRepository).save(user);
    }

    @Test
    void resetPassword_ShouldConsumeResetTokenBeforeFindingUser() {
        when(valueOperations.getAndDelete("password-reset:token:valid-token"))
                .thenReturn("user-1");
        when(userRepository.findById("user-1"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.encode("new-password"))
                .thenReturn("new-password-hash");

        passwordResetService.resetPassword(
                resetRequest("valid-token", "new-password")
        );

        verify(valueOperations).getAndDelete("password-reset:token:valid-token");
        verify(redisTemplate).delete("password-reset:user-token:user-1");
        verify(userRepository).findById("user-1");
    }
}
