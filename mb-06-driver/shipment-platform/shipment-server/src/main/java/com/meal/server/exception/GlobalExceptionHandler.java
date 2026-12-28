package com.meal.server.exception;

import com.meal.contract.common.ApiResponse;
import com.meal.contract.excetion.AppException;
import com.meal.contract.excetion.ErrorCode;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(AppException.class)
    ResponseEntity<ApiResponse<Void>> app(AppException e) {
        return build(e.getErrorCode());
    }

    @ExceptionHandler(IllegalStateException.class)
    ResponseEntity<ApiResponse<Void>> state(IllegalStateException e) {
        return build(ErrorCode.INVALID_STATUS);
    }

    @ExceptionHandler({OptimisticLockingFailureException.class,
            DataIntegrityViolationException.class})
    ResponseEntity<ApiResponse<Void>> conflict(Exception e) {
        return build(ErrorCode.CONFLICT);
    }

    private ResponseEntity<ApiResponse<Void>> build(ErrorCode code) {
        return ResponseEntity.status(code.getHttpStatusCode())
                .body(ApiResponse.<Void>builder()
                        .code(code.getCode())
                        .message(code.getMessage())
                        .build());
    }
}