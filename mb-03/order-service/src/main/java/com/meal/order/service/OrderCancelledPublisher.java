package com.meal.order.service;

import com.meal.contract.constant.OrderStatus;
import com.meal.contract.event.OrderStatusChangedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class OrderCancelledPublisher {
    private final KafkaTemplate<String, String> kafkaTemplate;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(OrderStatusChangedEvent event) {
        if (event.status() == OrderStatus.CANCELLED) {
            kafkaTemplate.send("order-cancelled", event.orderId(), event.orderId());
        }
    }
}
