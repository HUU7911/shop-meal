package com.meal.payment.service;

import com.meal.payment.entity.OutboxEvent;
import com.meal.payment.repository.OutboxRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class OutboxPublisher {
    OutboxRepository outboxRepository;
    KafkaTemplate<String, String> kafkaTemplate;

    @Scheduled(fixedDelay = 5_000)
    public void publish() {
        for (OutboxEvent e : outboxRepository.findTop100BySentAtIsNullOrderByCreatedAtAsc()) {
            try {
                kafkaTemplate.send(e.getTopic(), e.getMessageKey(), e.getPayload())
                        .get(10, TimeUnit.SECONDS);
                e.setSentAt(LocalDateTime.now());
                outboxRepository.save(e);
            } catch (Exception ex) {
                log.error("Publish outbox failed, id={}", e.getId(), ex);
                return; // thử lại ở lượt sau
            }
        }
    }
}
