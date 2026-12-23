package com.meal.payment.service;

import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OrderCancelledConsumer {
    private final PaymentService paymentService;

    @KafkaListener(topics = "order-cancelled", groupId = "payment-service",
            properties = "auto.offset.reset=earliest")
    public void onCancelled(ConsumerRecord<String, String> record) {
        paymentService.cancelByOrderId(record.key());
    }
}
