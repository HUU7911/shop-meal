package com.meal.chat.entity;

import java.time.Instant;

import lombok.*;
import lombok.experimental.FieldDefaults;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document("support_conversations")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Conversation {

    @Id
    String id;

    String customerId;
    String customerName;
    String customerAvatar;

    String staffId;
    String staffName;

    ConversationStatus status;

    // true: WAITING hoặc ASSIGNED
    // false: CLOSED
    @Builder.Default
    boolean active = true;

    String lastMessage;

    Instant createdDate;
    Instant modifiedDate;
}
