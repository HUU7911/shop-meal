package com.meal.tracking.service;

import com.meal.contract.constant.DeliveryStatus;
import com.meal.contract.excetion.AppException;
import com.meal.contract.excetion.ErrorCode;
import com.meal.core.dto.response.TrackingResponse;
import com.meal.core.entity.Delivery;
import com.meal.core.repository.ShipmentRepository;
import com.meal.tracking.repository.client.OrderClient;
import feign.FeignException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TrackingService {

    OrderClient orderClient;
    ShipmentRepository repository;
    DriverLocationService locations;

    public TrackingResponse track(String orderId) {
        try {
            orderClient.getMyOrder(orderId);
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