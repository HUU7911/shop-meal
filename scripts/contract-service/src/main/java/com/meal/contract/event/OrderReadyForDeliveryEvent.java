package com.meal.contract.event;

import java.math.BigDecimal;

public record OrderReadyForDeliveryEvent(
        String orderId, String orderCode, String receiverName,
        String phone, String address, BigDecimal codAmount) {
}