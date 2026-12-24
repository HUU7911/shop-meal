package com.meal.chat.mapper;

import java.util.List;

import org.mapstruct.Mapper;

import com.meal.chat.dto.request.ChatMessageRequest;
import com.meal.chat.dto.response.ChatMessageResponse;
import com.meal.chat.entity.ChatMessage;

@Mapper(componentModel = "spring")
public interface ChatMessageMapper {
    ChatMessageResponse toChatMessageResponse(ChatMessage chatMessage);

    ChatMessage toChatMessage(ChatMessageRequest request);

    List<ChatMessageResponse> toChatMessageResponses(List<ChatMessage> chatMessages);
}
