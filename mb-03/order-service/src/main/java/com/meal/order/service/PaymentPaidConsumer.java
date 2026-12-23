package com.meal.order.service;

import com.meal.contract.event.PaymentPaidEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class PaymentPaidConsumer {
    private final OrderService orderService;
    private final JsonMapper jsonMapper;

    @KafkaListener(topics = "payment-paid", groupId = "order-service",
            properties = "auto.offset.reset=earliest")
    public void onPaid(String payload) {
        orderService.applyPayment(jsonMapper.readValue(payload, PaymentPaidEvent.class));
    }
}
