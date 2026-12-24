package com.meal.notification.dto.response;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.Instant;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class NotificationResponse {

    String id;

    String title;

    String content;

    String type;

    String actionUrl;

    boolean read;

    Instant createdAt;

}

