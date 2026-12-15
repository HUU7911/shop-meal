package com.meal.search.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.nio.file.AccessDeniedException;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void handleException_genericException_returnsBadRequest() {
        var response = handler.handleException(new Exception("unexpected"));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
    }

    @Test
    void handleException_appException_returnsBadRequest() {
        var response = handler.handleException(new AppException(ErrorCode.SEARCH_UNAVAILABLE));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
    }

    @Test
    void handleException_accessDenied_returnsBadRequest() {
        var response = handler.handleException(new AccessDeniedException("denied"));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
    }
}
