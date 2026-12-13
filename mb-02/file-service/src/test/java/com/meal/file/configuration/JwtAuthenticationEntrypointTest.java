package com.meal.file.configuration;

import com.meal.file.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.InsufficientAuthenticationException;

import static org.junit.jupiter.api.Assertions.*;

public class JwtAuthenticationEntrypointTest {

    private JwtAuthenticationEntrypoint entrypoint;

    @BeforeEach
    void setUp() {
        entrypoint = new JwtAuthenticationEntrypoint();
    }

    @Test
    @DisplayName("commence - Trả về status 401 và body JSON đúng chuẩn ApiResponse")
    void commence_unauthorized_writesJsonResponse() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        entrypoint.commence(request, response, new InsufficientAuthenticationException("Unauthorized"));

        assertEquals(ErrorCode.UNAUTHORIZED.getHttpStatusCode().value(), response.getStatus());
        assertTrue(response.getContentType().startsWith(MediaType.APPLICATION_JSON_VALUE));
        String content = response.getContentAsString();
        assertTrue(content.contains(String.valueOf(ErrorCode.UNAUTHORIZED.getCode())));
        assertTrue(content.contains(ErrorCode.UNAUTHORIZED.getMessage()));
    }
}
