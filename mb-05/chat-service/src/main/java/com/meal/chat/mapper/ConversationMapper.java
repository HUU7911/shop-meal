package com.meal.chat.mapper;

import java.util.List;

import org.mapstruct.Mapper;

import com.meal.chat.dto.response.ConversationResponse;
import com.meal.chat.entity.Conversation;

@Mapper(componentModel = "spring")
public interface ConversationMapper {
    ConversationResponse toConversationResponse(Conversation conversation);

    List<ConversationResponse> toConversationResponseList(List<Conversation> conversations);
}
