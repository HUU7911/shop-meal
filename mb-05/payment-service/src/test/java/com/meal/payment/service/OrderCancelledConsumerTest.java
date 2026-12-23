package com.meal.payment.service;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;

class OrderCancelledConsumerTest {

    @Test
    void onCancelled_usesRecordKeyAsOrderId() {
        PaymentService service = mock(PaymentService.class);

        new OrderCancelledConsumer(service)
                .onCancelled(new ConsumerRecord<>("order-cancelled", 0, 0L, "o1", "ignored"));

        verify(service).cancelByOrderId("o1");
    }
}
