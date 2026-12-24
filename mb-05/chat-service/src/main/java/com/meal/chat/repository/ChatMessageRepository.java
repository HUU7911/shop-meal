package com.meal.chat.repository;

import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
import com.meal.chat.entity.ChatMessage;

public interface ChatMessageRepository extends MongoRepository<ChatMessage, String> {
    List<ChatMessage> findByConversationIdOrderByCreatedDateAsc(String conversationId);
}
