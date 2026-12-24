package com.meal.chat.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.meal.chat.entity.Conversation;
import com.meal.chat.entity.ConversationStatus;

public interface ConversationRepository extends MongoRepository<Conversation, String> {

    Optional<Conversation> findFirstByCustomerIdAndActiveTrue(String customerId);

    List<Conversation> findByStatusOrderByModifiedDateDesc(ConversationStatus status);

    List<Conversation> findByStaffIdAndStatusOrderByModifiedDateDesc(String staffId, ConversationStatus status);

    List<Conversation> findAllByOrderByModifiedDateDesc();

    List<Conversation> findByStaffIdOrderByModifiedDateDesc(String staffId);
}
