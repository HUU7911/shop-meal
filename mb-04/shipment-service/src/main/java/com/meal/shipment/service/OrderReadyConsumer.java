package com.meal.shipment.service;

import com.meal.contract.event.OrderReadyForDeliveryEvent;
import com.meal.shipment.dto.request.CreateDeliveryRequest;
import com.meal.shipment.repository.ShipmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class OrderReadyConsumer {

    private final ShipmentService shipmentService;
    private final ShipmentRepository repository;
    private final JsonMapper jsonMapper;

    @KafkaListener(topics = "order-ready-for-delivery", groupId = "shipment-service",
            properties = "auto.offset.reset=earliest")
    public void on(String payload) {
        var e = jsonMapper.readValue(payload, OrderReadyForDeliveryEvent.class);
        if (repository.existsByOrderId(e.orderId())) return;

        shipmentService.create(new CreateDeliveryRequest(e.orderId(), e.orderCode(),
                e.receiverName(), e.phone(), e.address(), e.codAmount()));
    }
}