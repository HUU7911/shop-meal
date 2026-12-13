package com.meal.file.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.AccessDeniedException;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

public class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @RestController
    @RequestMapping("/test-errors")
    static class DummyErrorController {

        @GetMapping("/app-exception")
        void throwAppException() {
            throw new AppException(ErrorCode.FILE_NOT_FOUND);
        }

        @GetMapping("/access-denied")
        void throwAccessDenied() throws AccessDeniedException {
            throw new AccessDeniedException("Forbidden");
        }

        @GetMapping("/generic")
        void throwGeneric() {
            throw new RuntimeException("Unexpected boom");
        }
    }

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new DummyErrorController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("handleException(AppException) - Trả đúng code và message theo ErrorCode")
    void handleAppException_returnsExpectedBody() throws Exception {
        mockMvc.perform(get("/test-errors/app-exception").accept(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(ErrorCode.FILE_NOT_FOUND.getCode()))
                .andExpect(jsonPath("$.message").value(ErrorCode.FILE_NOT_FOUND.getMessage()));
    }

    @Test
    @DisplayName("handleException(AccessDeniedException) - Trả lỗi UNCATEGORIZED theo handler hiện tại")
    void handleAccessDenied_returnsExpectedBody() throws Exception {
        mockMvc.perform(get("/test-errors/access-denied").accept(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(ErrorCode.UNCATEGORIZED.getCode()))
                .andExpect(jsonPath("$.message").value(ErrorCode.UNCATEGORIZED.getMessage()));
    }

    @Test
    @DisplayName("handleException(Exception) - Trả badRequest và message ngoại lệ")
    void handleGenericException_returnsBadRequest() throws Exception {
        mockMvc.perform(get("/test-errors/generic").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.UNCATEGORIZED.getCode()))
                .andExpect(jsonPath("$.message").value("Unexpected boom"));
    }
}
