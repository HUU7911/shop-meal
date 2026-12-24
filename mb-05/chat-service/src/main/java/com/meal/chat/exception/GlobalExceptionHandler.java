package com.meal.chat.exception;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import com.meal.contract.common.ApiResponse;

@ControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(AppException.class)
    ResponseEntity<ApiResponse<Void>> handle(AppException e) {
        ErrorCode error = e.getErrorCode();
        return ResponseEntity.status(error.getHttpStatusCode())
                .body(ApiResponse.<Void>builder().code(error.getCode()).message(error.getMessage()).build());
    }
}
