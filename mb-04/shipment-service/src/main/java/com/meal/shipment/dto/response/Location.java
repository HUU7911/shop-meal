package com.meal.shipment.dto.response;

import jakarta.validation.constraints.*;

public record Location(
        @NotNull @DecimalMin("-90") @DecimalMax("90") Double lat,
        @NotNull @DecimalMin("-180") @DecimalMax("180") Double lng) {
}
