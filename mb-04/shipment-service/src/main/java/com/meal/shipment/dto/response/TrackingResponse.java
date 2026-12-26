package com.meal.shipment.dto.response;

import com.meal.contract.constant.DeliveryStatus;

public record TrackingResponse(DeliveryStatus status, Location location) {
}
