package com.meal.notification.controller;

import com.meal.contract.event.NotificationEvent;
import com.meal.notification.dto.request.Recipient;
import com.meal.notification.dto.request.SendEmailRequest;
import com.meal.notification.service.EmailService;
import com.meal.notification.service.NotificationService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Slf4j
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class NotificationConsume {

    EmailService emailService;
    NotificationService notificationService;

    @KafkaListener(
            topics = {
                    "order-notification",
                    "internal-create-staff",
                    "create-user",
                    "password-reset-otp"
            }
    )
    public void consume(NotificationEvent event) {

        log.info("Received notification event: channel={}, recipient={}, templateCode={}",
                event.getChannel(),
                event.getRecipient(),
                event.getTemplateCode());

        if (event.getChannel() == null) {
            throw new IllegalArgumentException("Notification channel is required");
        }

        switch (event.getChannel().toUpperCase()) {
            case "EMAIL" -> sendEmail(event);
            case "IN_APP" -> notificationService.createNotification(event);
            default -> throw new IllegalArgumentException("Unsupported notification channel: " + event.getChannel());
        }
    }

    private void sendEmail(NotificationEvent event) {
        emailService.sendEmail(
                SendEmailRequest.builder()
                        .to(List.of(Recipient.builder()
                                .email(event.getRecipient())
                                .build()))
                        .subject(event.getSubject())
                        .htmlContent(event.getBody())
                        .build()
        );
    }
}
