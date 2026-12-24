package com.meal.chat.controller;

import java.util.List;

import com.meal.contract.common.ApiResponse;
import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;

import com.meal.chat.dto.request.ConversationRequest;
import com.meal.chat.dto.response.ConversationResponse;
import com.meal.chat.service.ConversationService;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@RestController
@RequiredArgsConstructor
@RequestMapping("conversations")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ConversationController {
    ConversationService conversationService;

    @PostMapping("/create")
    ApiResponse<ConversationResponse> createConversation(@RequestBody @Valid ConversationRequest request) {
        return ApiResponse.<ConversationResponse>builder()
                .results(conversationService.create(request))
                .build();
    }

    @GetMapping("/my-conversations")
    ApiResponse<List<ConversationResponse>> myConversations() {
        return ApiResponse.<List<ConversationResponse>>builder()
                .results(conversationService.myConversations())
                .build();
    }
}