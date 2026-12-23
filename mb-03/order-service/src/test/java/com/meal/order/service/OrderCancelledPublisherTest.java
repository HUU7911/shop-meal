package com.meal.order.service;

import com.meal.contract.constant.OrderStatus;
import com.meal.contract.event.OrderStatusChangedEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderCancelledPublisherTest {

    @Mock
    KafkaTemplate<String, String> kafkaTemplate;
    @InjectMocks
    OrderCancelledPublisher publisher;

    @Test
    void cancelled_sendsEvent() {
        publisher.on(new OrderStatusChangedEvent("o1", "MEAL1", "u1", OrderStatus.CANCELLED));

        verify(kafkaTemplate).send("order-cancelled", "o1", "o1");
    }

    @Test
    void otherStatus_sendsNothing() {
        publisher.on(new OrderStatusChangedEvent("o1", "MEAL1", "u1", OrderStatus.CONFIRMED));

        verifyNoInteractions(kafkaTemplate);
    }
}
