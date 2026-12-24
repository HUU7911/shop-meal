package com.meal.chat.entity;

import java.time.Instant;

import lombok.*;
import lombok.experimental.FieldDefaults;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document("support_messages")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ChatMessage {

    @Id
    String id;

    @Indexed
    String conversationId;

    String senderId;
    String senderName;

    // CUSTOMER | STAFF | ADMIN
    String senderRole;

    String message;

    Instant createdDate;
}
