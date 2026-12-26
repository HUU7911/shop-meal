package com.meal.shipment.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public enum ErrorCode {

    UNAUTHENTICATED(1001, "unauthenticated", HttpStatus.UNAUTHORIZED),
    DELIVERY_NOT_FOUND(2001, "Delivery not found", HttpStatus.NOT_FOUND),
    DELIVERY_EXISTED(2002, "Delivery already exists", HttpStatus.CONFLICT),
    DRIVER_BUSY(2003, "Driver already has an active delivery", HttpStatus.CONFLICT),
    INVALID_STATUS(2004, "Invalid delivery status transition", HttpStatus.CONFLICT),
    CONFLICT(2005, "Data was changed by another request", HttpStatus.CONFLICT);
    ;

    private int code;
    private String message;
    private HttpStatusCode httpStatusCode;
}
