package com.meal.notification.service;

import com.meal.contract.constant.NotificationType;
import com.meal.contract.event.NotificationEvent;
import com.meal.notification.dto.response.NotificationResponse;
import com.meal.notification.entity.Notification;
import com.meal.notification.mapper.NotificationMapper;
import com.meal.notification.repository.NotificationRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class NotificationService {

    NotificationMapper notificationMapper;
    NotificationRepository notificationRepository;

    public NotificationResponse createNotification(NotificationEvent event) {

        validateEvent(event);

        if (!"IN_APP".equalsIgnoreCase(event.getChannel())) {
            throw new IllegalArgumentException("Unsupported notification channel: " + event.getChannel());
        }

        Map<String, Object> parameters = event.getParameters();

        NotificationType type = resolveNotificationType(parameters);
        String actionUrl = resolveActionUrl(parameters);

        Notification notification = Notification.builder()
                .userId(event.getRecipient())
                .title(event.getSubject())
                .content(event.getBody())
                .type(type)
                .actionUrl(actionUrl)
                .read(false)
                .createdAt(Instant.now())
                .build();

        return notificationMapper.toNotificationResponse(notificationRepository.save(notification));
    }

    public List<NotificationResponse> getMyNotifications() {

        String userId = getCurrentUserId();

        return notificationRepository
                .findAllByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(notificationMapper::toNotificationResponse)
                .toList();
    }

    public long getUnreadCount() {
        return notificationRepository
                .countByUserIdAndReadFalse(getCurrentUserId());
    }

    public void markAsRead(String notificationId) {

        String userId = getCurrentUserId();

        Notification notification = notificationRepository
                .findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Notification not found"));

        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(Instant.now());

            notificationRepository.save(notification);
        }
    }

    public void markAllAsRead() {

        String userId = getCurrentUserId();

        List<Notification> notifications = notificationRepository.findAllByUserIdOrderByCreatedAtDesc(userId);

        Instant now = Instant.now();

        notifications.stream()
                .filter(notification -> !notification.isRead())
                .forEach(notification -> {
                    notification.setRead(true);
                    notification.setReadAt(now);
                });

        notificationRepository.saveAll(notifications);
    }

    private NotificationType resolveNotificationType(Map<String, Object> parameters) {

        if (parameters == null) {
            return NotificationType.SYSTEM;
        }

        Object value = parameters.get("notificationType");

        if (value == null || !StringUtils.hasText(value.toString())) {
            return NotificationType.SYSTEM;
        }

        try {
            return NotificationType.valueOf(value.toString().trim().toUpperCase());
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Invalid notificationType: " + value);
        }
    }

    private String resolveActionUrl(Map<String, Object> parameters) {

        if (parameters == null) {
            return null;
        }

        Object value = parameters.get("actionUrl");

        return value != null ? value.toString() : null;
    }

    private void validateEvent(NotificationEvent event) {

        if (event == null) {
            throw new IllegalArgumentException("Notification event must not be null");
        }

        if (!StringUtils.hasText(event.getChannel())) {
            throw new IllegalArgumentException("Notification channel is required");
        }

        if (!StringUtils.hasText(event.getRecipient())) {
            throw new IllegalArgumentException("Notification recipient is required");
        }

        if (!StringUtils.hasText(event.getSubject())) {
            throw new IllegalArgumentException("Notification subject is required");
        }

        if (!StringUtils.hasText(event.getBody())) {
            throw new IllegalArgumentException("Notification body is required");
        }
    }

    private String getCurrentUserId() {

        var authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalStateException("User is not authenticated");
        }

        return authentication.getName();
    }
}
