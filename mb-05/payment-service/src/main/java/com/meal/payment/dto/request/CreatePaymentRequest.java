package com.meal.payment.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreatePaymentRequest(

        @NotBlank(message = "Order ID must not be blank")
        String orderId,

        @NotNull(message = "Amount must not be null")
        @Min(value = 1000, message = "Amount must be at least 1000")
        BigDecimal amount

) {}