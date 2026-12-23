package com.meal.order.service;

import com.meal.contract.event.PaymentPaidEvent;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.mockito.Mockito.*;

class PaymentPaidConsumerTest {

    @Test
    void onPaid_parsesJsonAndAppliesPayment() {
        OrderService orderService = mock(OrderService.class);
        JsonMapper mapper = JsonMapper.builder().build();
        PaymentPaidEvent event = new PaymentPaidEvent(
                "o1", 123L, new BigDecimal("100000.00"), LocalDateTime.of(2026, 12, 24, 10, 0));

        new PaymentPaidConsumer(orderService, mapper).onPaid(mapper.writeValueAsString(event));

        verify(orderService).applyPayment(event);
    }
}
