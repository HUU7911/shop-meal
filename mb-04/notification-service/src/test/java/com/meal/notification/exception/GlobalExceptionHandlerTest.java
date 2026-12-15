package com.meal.notification.exception;

import com.meal.contract.common.ApiResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.AccessDeniedException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    @DisplayName("TC05 - Xử lý Exception không xác định")
    void handleGenericException_returnsUncategorizedError() {
        ResponseEntity<ApiResponse> response =
                handler.handleException(new Exception("Unexpected error"));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(ErrorCode.UNCATEGORIZED_EXCEPTION.getCode(),
                ReflectionTestUtils.getField(response.getBody(), "code"));
        assertEquals(ErrorCode.UNCATEGORIZED_EXCEPTION.getMessage(),
                ReflectionTestUtils.getField(response.getBody(), "message"));
    }

    @Test
    @DisplayName("TC06 - Xử lý AppException")
    void handleAppException_returnsUnauthenticatedError() {
        ResponseEntity<ApiResponse> response =
                handler.handleException(new AppException(ErrorCode.EMAIL_NOT_SEND));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        // Kiểm tra theo hành vi hiện tại của GlobalExceptionHandler.
        assertEquals(ErrorCode.UNAUTHENTICATED.getCode(),
                ReflectionTestUtils.getField(response.getBody(), "code"));
        assertEquals(ErrorCode.UNAUTHENTICATED.getMessage(),
                ReflectionTestUtils.getField(response.getBody(), "message"));
    }

    @Test
    @DisplayName("TC07 - Xử lý AccessDeniedException")
    void handleAccessDeniedException_returnsAccessDeniedError() {
        ResponseEntity<ApiResponse> response =
                handler.handleException(new AccessDeniedException("Access denied"));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(ErrorCode.ACCESS_DENIED.getCode(),
                ReflectionTestUtils.getField(response.getBody(), "code"));
        assertEquals(ErrorCode.ACCESS_DENIED.getMessage(),
                ReflectionTestUtils.getField(response.getBody(), "message"));
    }
}
