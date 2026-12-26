package com.meal.shipment.service;

import com.meal.contract.constant.DeliveryStatus;
import com.meal.shipment.dto.response.TrackingResponse;
import com.meal.shipment.entity.Delivery;
import com.meal.shipment.exception.AppException;
import com.meal.shipment.exception.ErrorCode;
import com.meal.shipment.repository.ShipmentRepository;
import com.meal.shipment.repository.httpclient.OrderClient;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TrackingService {

    private final OrderClient orderClient;
    private final ShipmentRepository repository;
    private final DriverLocationService locations;

    public TrackingResponse track(String orderId) {
        try {
            orderClient.getMyOrder(orderId); // kiểm tra chủ đơn
        } catch (FeignException.FeignClientException e) {
            throw new AppException(ErrorCode.DELIVERY_NOT_FOUND);
        }

        Delivery delivery = repository.findByOrderId(orderId)
                .orElseThrow(() -> new AppException(ErrorCode.DELIVERY_NOT_FOUND));

        boolean active = delivery.getStatus() == DeliveryStatus.ASSIGNED
                || delivery.getStatus() == DeliveryStatus.PICKED_UP;

        return new TrackingResponse(delivery.getStatus(),
                active ? locations.find(delivery.getDriverId()) : null);
    }
}