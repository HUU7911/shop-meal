package com.meal.payment.service;

import com.meal.payment.entity.OutboxEvent;
import com.meal.payment.repository.OutboxRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OutboxPublisherTest {

    @Mock
    OutboxRepository outboxRepository;
    @Mock
    KafkaTemplate<String, String> kafkaTemplate;
    @InjectMocks
    OutboxPublisher publisher;

    @Test
    void publish_success_marksEventSent() {
        OutboxEvent event = new OutboxEvent("payment-paid", "o1", "{}");
        when(outboxRepository.findTop100BySentAtIsNullOrderByCreatedAtAsc()).thenReturn(List.of(event));
        when(kafkaTemplate.send("payment-paid", "o1", "{}"))
                .thenReturn(CompletableFuture.completedFuture(null));

        publisher.publish();

        assertNotNull(event.getSentAt());
        verify(outboxRepository).save(event);
    }

    @Test
    void publish_failure_keepsEventAndStops() {
        OutboxEvent first = new OutboxEvent("payment-paid", "o1", "{}");
        OutboxEvent second = new OutboxEvent("payment-paid", "o2", "{}");
        when(outboxRepository.findTop100BySentAtIsNullOrderByCreatedAtAsc())
                .thenReturn(List.of(first, second));
        when(kafkaTemplate.send("payment-paid", "o1", "{}"))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("Kafka down")));

        publisher.publish();

        assertNull(first.getSentAt());
        verify(kafkaTemplate, never()).send("payment-paid", "o2", "{}");
        verify(outboxRepository, never()).save(any());
    }
}
