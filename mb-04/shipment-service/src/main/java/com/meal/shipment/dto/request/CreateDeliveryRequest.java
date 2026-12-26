package com.meal.shipment.dto.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record CreateDeliveryRequest(
        @NotBlank String orderId,
        @NotBlank @Size(max = 20) String orderCode,
        @NotBlank @Size(max = 100) String receiverName,
        @NotBlank @Size(max = 20) String phone,
        @NotBlank @Size(max = 500) String address,
        @NotNull @PositiveOrZero BigDecimal codAmount) {
}