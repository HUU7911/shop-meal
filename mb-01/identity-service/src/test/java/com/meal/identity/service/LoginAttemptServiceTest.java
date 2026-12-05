package com.meal.identity.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoginAttemptServiceTest {
    @Mock StringRedisTemplate redis;
    @Mock ValueOperations<String, String> values;
    @InjectMocks LoginAttemptService service;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "maxAttempts", 3);
        ReflectionTestUtils.setField(service, "windowMinutes", 15L);
        ReflectionTestUtils.setField(service, "lockMinutes", 10L);
        lenient().when(redis.opsForValue()).thenReturn(values);
    }

    @Test
    void getLockRemainingSeconds_WithPositiveTtl_ShouldReturnTtl() {
        when(redis.getExpire("login:lock:user@example.com")).thenReturn(120L);
        assertEquals(120L, service.getLockRemainingSeconds(" USER@example.com "));
    }

    @Test
    void getLockRemainingSeconds_WithNullOrNonPositiveTtl_ShouldReturnZero() {
        when(redis.getExpire("login:lock:user")).thenReturn(null);
        assertEquals(0L, service.getLockRemainingSeconds("user"));
        when(redis.getExpire("login:lock:user2")).thenReturn(-1L);
        assertEquals(0L, service.getLockRemainingSeconds("user2"));
    }

    @Test
    void recordFailure_BelowLimit_ShouldIncrementAndSetWindowExpiry() {
        when(values.increment("login:fail:user")).thenReturn(2L);
        service.recordFailure(" USER ");
        verify(redis).expire("login:fail:user", Duration.ofMinutes(15));
        verify(values, never()).set(anyString(), anyString(), any(Duration.class));
        verify(redis, never()).delete("login:fail:user");
    }

    @Test
    void recordFailure_AtLimit_ShouldLockAndDeleteFailureCounter() {
        when(values.increment("login:fail:user")).thenReturn(3L);
        service.recordFailure("USER");
        verify(values).set("login:lock:user", "1", Duration.ofMinutes(10));
        verify(redis).delete("login:fail:user");
    }

    @Test
    void recordFailure_WhenCounterIsNull_ShouldNotLock() {
        when(values.increment("login:fail:user")).thenReturn(null);
        service.recordFailure("user");
        verify(redis).expire("login:fail:user", Duration.ofMinutes(15));
        verify(values, never()).set(anyString(), anyString(), any(Duration.class));
    }

    @Test
    void recordSuccess_ShouldDeleteNormalizedFailureKey() {
        service.recordSuccess("  USER@Example.COM ");
        verify(redis).delete("login:fail:user@example.com");
    }

    @Test
    void normalize_NullOrBlank_ShouldUseEmptySuffix() {
        when(redis.getExpire("login:lock:")).thenReturn(0L);
        assertEquals(0L, service.getLockRemainingSeconds(null));
        assertEquals(0L, service.getLockRemainingSeconds("   "));
    }

    @Test
    void normalize_ShouldTruncateLongUsernameToOneHundredCharacters() {
        String longName = "A".repeat(120);
        String normalized = "a".repeat(100);
        when(redis.getExpire("login:lock:" + normalized)).thenReturn(5L);
        assertEquals(5L, service.getLockRemainingSeconds(longName));
    }
}
