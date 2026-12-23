package com.meal.order.service;

import com.meal.contract.constant.OrderStatus;
import com.meal.contract.constant.PaymentStatus;
import com.meal.contract.event.OrderStatusChangedEvent;
import com.meal.contract.event.PaymentPaidEvent;
import com.meal.order.entity.Order;
import com.meal.order.exception.AppException;
import com.meal.order.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceApplyPaymentTest {

    @Mock
    OrderRepository orderRepository;
    @Mock
    ApplicationEventPublisher eventPublisher;
    @InjectMocks
    OrderService orderService;

    @Test
    void pendingOrder_becomesPaidAndConfirmed() {
        Order order = givenOrder(OrderStatus.PENDING, PaymentStatus.UNPAID);

        orderService.applyPayment(event("100000"));

        assertEquals(PaymentStatus.PAID, order.getPaymentStatus());
        assertEquals(OrderStatus.CONFIRMED, order.getStatus());
        verify(eventPublisher).publishEvent(any(OrderStatusChangedEvent.class));
    }

    @Test
    void processingOrder_keepsStatus() {
        Order order = givenOrder(OrderStatus.PROCESSING, PaymentStatus.UNPAID);

        orderService.applyPayment(event("100000"));

        assertEquals(PaymentStatus.PAID, order.getPaymentStatus());
        assertEquals(OrderStatus.PROCESSING, order.getStatus());
    }

    @Test
    void duplicateEvent_isIgnored() {
        givenOrder(OrderStatus.CONFIRMED, PaymentStatus.PAID);

        orderService.applyPayment(event("100000"));

        verifyNoInteractions(eventPublisher);
    }

    @Test
    void amountMismatch_leavesOrderUnpaid() {
        Order order = givenOrder(OrderStatus.PENDING, PaymentStatus.UNPAID);

        orderService.applyPayment(event("50000"));

        assertEquals(PaymentStatus.UNPAID, order.getPaymentStatus());
        assertEquals(OrderStatus.PENDING, order.getStatus());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void cancelledOrder_isPaidButStaysCancelled() {
        Order order = givenOrder(OrderStatus.CANCELLED, PaymentStatus.UNPAID);

        orderService.applyPayment(event("100000"));

        assertEquals(PaymentStatus.PAID, order.getPaymentStatus());
        assertEquals(OrderStatus.CANCELLED, order.getStatus());
    }

    @Test
    void unknownOrder_throws() {
        when(orderRepository.findById("o1")).thenReturn(Optional.empty());

        assertThrows(AppException.class, () -> orderService.applyPayment(event("100000")));
    }

    private Order givenOrder(OrderStatus status, PaymentStatus paymentStatus) {
        Order order = Order.builder()
                .id("o1")
                .orderCode("MEAL1")
                .userId("u1")
                .status(status)
                .paymentStatus(paymentStatus)
                .totalAmount(new BigDecimal("100000.00"))
                .build();
        when(orderRepository.findById("o1")).thenReturn(Optional.of(order));
        return order;
    }

    private PaymentPaidEvent event(String amount) {
        return new PaymentPaidEvent("o1", 123L, new BigDecimal(amount), LocalDateTime.now());
    }
}
