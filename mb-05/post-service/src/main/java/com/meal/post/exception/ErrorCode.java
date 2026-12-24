package com.meal.post.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public enum ErrorCode {

    UNCATEGORIZED_EXCEPTION(9999, "uncategorized exception", HttpStatus.BAD_GATEWAY),
    UNAUTHENTICATED(1001, "unauthenticated", HttpStatus.UNAUTHORIZED),
    INVALID_KEY(1002, "invalid key", HttpStatus.BAD_REQUEST),
    NOT_FOUND(1003, "not found", HttpStatus.NOT_FOUND),
    SERVICE_UNAVAILABLE(1004, "Product service is unavailable, please try again", HttpStatus.SERVICE_UNAVAILABLE),
    AD_NOT_FOUND(1005, "advertisement not found", HttpStatus.NOT_FOUND),
    YOU_CAN_NOT_OWNER_AD(1006, "can not owner ad", HttpStatus.CONFLICT)
    ;

    private int code;
    private String message;
    private HttpStatusCode statusCode;
}
