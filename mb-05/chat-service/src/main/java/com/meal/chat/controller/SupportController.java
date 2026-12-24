package com.meal.chat.controller;

import java.util.List;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.meal.chat.dto.request.ChatMessageRequest;
import com.meal.chat.entity.ChatMessage;
import com.meal.chat.entity.Conversation;
import com.meal.chat.service.SupportService;

import com.meal.contract.common.ApiResponse;

@RestController
@RequiredArgsConstructor
@RequestMapping("/support")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class SupportController {

    SupportService service;

    @PostMapping("/conversations")
    public ApiResponse<Conversation> open() {
        return ApiResponse.<Conversation>builder()
                .results(service.openMine())
                .build();
    }

    @GetMapping("/conversations/current")
    public ApiResponse<Conversation> current() {
        return ApiResponse.<Conversation>builder()
                .results(service.currentMine())
                .build();
    }

    @GetMapping("/conversations/waiting")
    public ApiResponse<List<Conversation>> waiting() {
        return ApiResponse.<List<Conversation>>builder()
                .results(service.waiting())
                .build();
    }

    @GetMapping("/conversations/mine")
    public ApiResponse<List<Conversation>> mine() {
        return ApiResponse.<List<Conversation>>builder()
                .results(service.assignedToMe())
                .build();
    }

    @GetMapping("/conversations/all")
    public ApiResponse<List<Conversation>> all() {
        return ApiResponse.<List<Conversation>>builder()
                .results(service.allConversations())
                .build();
    }

    @PostMapping("/conversations/{id}/claim")
    public ApiResponse<Conversation> claim(@PathVariable String id) {
        return ApiResponse.<Conversation>builder()
                .results(service.claim(id))
                .build();
    }

    @PostMapping("/conversations/{id}/takeover")
    public ApiResponse<Conversation> takeover(@PathVariable String id) {
        return ApiResponse.<Conversation>builder()
                .results(service.takeover(id))
                .build();
    }

    @PostMapping("/conversations/{id}/close")
    public ApiResponse<Conversation> close(@PathVariable String id) {
        return ApiResponse.<Conversation>builder()
                .results(service.close(id))
                .build();
    }

    @GetMapping("/conversations/{id}/messages")
    public ApiResponse<List<ChatMessage>> history(@PathVariable String id) {
        return ApiResponse.<List<ChatMessage>>builder()
                .results(service.history(id))
                .build();
    }

    @PostMapping("/messages")
    public ApiResponse<ChatMessage> send(@RequestBody @Valid ChatMessageRequest request) {
        return ApiResponse.<ChatMessage>builder()
                .results(service.send(request))
                .build();
    }
}
