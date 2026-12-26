package com.meal.order.service;

import com.meal.contract.constant.OrderStatus;
import com.meal.contract.constant.PaymentStatus;
import com.meal.contract.event.OrderReadyForDeliveryEvent;
import com.meal.contract.event.OrderStatusChangedEvent;
import com.meal.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
public class DeliveryRequestPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final OrderRepository orderRepository;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(OrderStatusChangedEvent event) {
        if (event.status() != OrderStatus.PROCESSING) return;

        orderRepository.findById(event.orderId()).ifPresent(order -> {
            BigDecimal cod = order.getPaymentStatus() == PaymentStatus.PAID
                    ? BigDecimal.ZERO
                    : order.getTotalAmount();

            kafkaTemplate.send("order-ready-for-delivery", order.getId(),
                    new OrderReadyForDeliveryEvent(order.getId(), order.getOrderCode(),
                            order.getReceiverName(), order.getPhone(),
                            order.getAddress(), cod));
        });
    }
}