package com.meal.shipment.dto.response;

import com.meal.contract.constant.DeliveryStatus;
import com.meal.shipment.entity.Delivery;
import java.math.BigDecimal;

public record DeliveryResponse(
        Long id, String orderId, String orderCode, String receiverName,
        String phone, String address, BigDecimal codAmount,
        String driverId, DeliveryStatus status) {

    public static DeliveryResponse from(Delivery d) {
        return new DeliveryResponse(d.getId(), d.getOrderId(), d.getOrderCode(),
                d.getReceiverName(), d.getPhone(), d.getAddress(), d.getCodAmount(),
                d.getDriverId(), d.getStatus());
    }

    // Shipper chưa nhận đơn thì chưa được xem tên và số điện thoại khách
    public static DeliveryResponse masked(Delivery d) {
        return new DeliveryResponse(d.getId(), d.getOrderId(), d.getOrderCode(),
                null, null, d.getAddress(), d.getCodAmount(), null, d.getStatus());
    }
}