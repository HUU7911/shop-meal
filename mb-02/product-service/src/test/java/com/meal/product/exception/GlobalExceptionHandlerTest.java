package com.meal.product.exception;

import com.meal.product.dto.ApiResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;

public class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    @DisplayName("handleException(Exception) - Trả về 400 Bad Request với mã UNCATEGORIZED")
    void handleUncategorizedException_success() {
        ResponseEntity<ApiResponse> response = handler.handleException(new RuntimeException("Unexpected error"));

        assertEquals(400, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals(ErrorCode.UNCATEGORIZED.getCode(), response.getBody().getCode());
        assertEquals("Unexpected error", response.getBody().getMessage());
    }
}
