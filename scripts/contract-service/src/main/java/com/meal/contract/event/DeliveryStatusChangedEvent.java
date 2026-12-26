package com.meal.contract.event;

import com.meal.contract.constant.DeliveryStatus;

public record DeliveryStatusChangedEvent(String orderId, DeliveryStatus status) {
}