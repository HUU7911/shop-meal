package com.meal.chat.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public enum ErrorCode {

    UNCATEGORIZED_EXCEPTION(9999, "uncategorized", HttpStatus.UNAUTHORIZED),
    UNAUTHENTICATED(1001, "unauthenticated", HttpStatus.UNAUTHORIZED),
    CONVERSATION_NOT_FOUND(1002, "conversation not found", HttpStatus.NOT_FOUND),
    FORBIDDEN(1003, "forbidden", HttpStatus.FORBIDDEN),
    CONVERSATION_ALREADY_CLAIMED(1004, "conversation already claimed", HttpStatus.CONFLICT),
    CONVERSATION_CLOSED(1005, "conversation closed", HttpStatus.CONFLICT),
    CONVERSATION_NOT_WAITING(1006, "conversation is not waiting", HttpStatus.CONFLICT),
    MESSAGE_EMPTY(1007, "message cannot be empty", HttpStatus.BAD_REQUEST),
    MESSAGE_TOO_LONG(1008, "message is too long", HttpStatus.BAD_REQUEST);
    ;

    private int code;
    private String message;
    private HttpStatusCode httpStatusCode;
}
