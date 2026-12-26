package com.meal.order.service;

import com.meal.contract.constant.DeliveryStatus;
import com.meal.contract.constant.OrderStatus;
import com.meal.contract.event.DeliveryStatusChangedEvent;
import com.meal.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class DeliveryStatusConsumer {

    private final OrderService orderService;
    private final OrderRepository orderRepository;
    private final JsonMapper jsonMapper;

    @KafkaListener(topics = "delivery-status-changed", groupId = "order-service",
            properties = "auto.offset.reset=earliest")
    public void on(String payload) {
        var event = jsonMapper.readValue(payload, DeliveryStatusChangedEvent.class);
        if (event.status() != DeliveryStatus.DELIVERED) return;

        // Bỏ qua tin nhắn lặp: chỉ hoàn tất đơn đang PROCESSING
        orderRepository.findById(event.orderId())
                .filter(order -> order.getStatus() == OrderStatus.PROCESSING)
                .ifPresent(order -> orderService.updateStatus(order.getId(), OrderStatus.COMPLETED));
    }
}