
package com.meal.payment.configuration;

import com.meal.payment.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;

import static org.junit.jupiter.api.Assertions.*;

class JwtAuthenticationEntrypointTest {

    private JwtAuthenticationEntrypoint jwtAuthenticationEntrypoint;

    private MockHttpServletRequest request;

    private MockHttpServletResponse response;

    @BeforeEach
    void setUp() {
        jwtAuthenticationEntrypoint = new JwtAuthenticationEntrypoint();

        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
    }

    // 1. Kiểm tra HTTP Status khi người dùng chưa xác thực
    @Test
    void commence_ShouldReturnUnauthorizedStatus() throws Exception {

        BadCredentialsException exception =
                new BadCredentialsException("Invalid JWT token");

        jwtAuthenticationEntrypoint.commence(
                request,
                response,
                exception
        );

        assertEquals(401, response.getStatus());
    }

    // 2. Kiểm tra Content-Type trả về là JSON
    @Test
    void commence_ShouldReturnJsonContentType() throws Exception {

        BadCredentialsException exception =
                new BadCredentialsException("Authentication failed");

        jwtAuthenticationEntrypoint.commence(
                request,
                response,
                exception
        );

        assertEquals(
                MediaType.APPLICATION_JSON_VALUE,
                response.getContentType()
        );
    }

    // 3. Kiểm tra Error Code trả về
    @Test
    void commence_ShouldReturnUnauthenticatedErrorCode() throws Exception {

        BadCredentialsException exception =
                new BadCredentialsException("Invalid credentials");

        jwtAuthenticationEntrypoint.commence(
                request,
                response,
                exception
        );

        String responseBody = response.getContentAsString();

        assertTrue(
                responseBody.contains(
                        String.valueOf(ErrorCode.UNAUTHENTICATED.getCode())
                )
        );
    }

    // 4. Kiểm tra thông báo lỗi trả về
    @Test
    void commence_ShouldReturnUnauthenticatedMessage() throws Exception {

        BadCredentialsException exception =
                new BadCredentialsException("Invalid JWT token");

        jwtAuthenticationEntrypoint.commence(
                request,
                response,
                exception
        );

        String responseBody = response.getContentAsString();

        assertTrue(
                responseBody.contains(
                        ErrorCode.UNAUTHENTICATED.getMessage()
                )
        );
    }

    // 5. Kiểm tra response đã được ghi và flush
    @Test
    void commence_ShouldFlushResponse() throws Exception {

        BadCredentialsException exception =
                new BadCredentialsException("Authentication failed");

        jwtAuthenticationEntrypoint.commence(
                request,
                response,
                exception
        );

        assertTrue(response.isCommitted());
        assertFalse(response.getContentAsString().isEmpty());
    }

    // 6. Kiểm tra nội dung JSON trả về
    @Test
    void commence_ShouldReturnValidErrorResponse() throws Exception {

        BadCredentialsException exception =
                new BadCredentialsException("Invalid token");

        jwtAuthenticationEntrypoint.commence(
                request,
                response,
                exception
        );

        String responseBody = response.getContentAsString();

        assertNotNull(responseBody);
        assertTrue(responseBody.contains("\"code\""));
        assertTrue(responseBody.contains("\"message\""));
        assertTrue(responseBody.contains("1002"));
        assertTrue(responseBody.contains("unauthenticated"));
    }
}
