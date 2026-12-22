package com.meal.notification.entity;

import com.meal.contract.constant.NotificationType;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.MongoId;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Document(collection = "notifications")
public class Notification {

    @MongoId
    String id;

    String userId;

    String title;

    String content;

    NotificationType type;

    String actionUrl;

    @Builder.Default
    boolean read = false;

    Instant readAt;

    @CreatedDate
    Instant createdAt;
}
