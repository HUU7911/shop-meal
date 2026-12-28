package com.meal.core.dto.response;

import com.meal.contract.constant.DeliveryStatus;
import com.meal.contract.dto.Location;

public record TrackingResponse(DeliveryStatus status, Location location) {
}
