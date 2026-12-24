package com.meal.chat.controller;

import java.util.List;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.experimental.NonFinal;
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
public class SupportController {

    @NonFinal
    private static final String STAFF = "hasAnyRole('STAFF','ADMIN')";

    @NonFinal
    private static final String ADMIN = "hasRole('ADMIN')";

    private final SupportService service;

    @PostMapping("/conversations")
    public ApiResponse<Conversation> open() {
        return ok(service.openMine());
    }

    @PreAuthorize(STAFF)
    @GetMapping("/conversations/waiting")
    public ApiResponse<List<Conversation>> waiting() {
        return ok(service.waiting());
    }

    @PreAuthorize(STAFF)
    @GetMapping("/conversations/mine")
    public ApiResponse<List<Conversation>> mine() {
        return ok(service.assignedToMe());
    }

    @PreAuthorize(ADMIN)
    @GetMapping("/conversations/all")
    public ApiResponse<List<Conversation>> all() {
        return ok(service.allConversations());
    }

    @PreAuthorize(STAFF)
    @PostMapping("/conversations/{id}/claim")
    public ApiResponse<Conversation> claim(@PathVariable String id) {
        return ok(service.claim(id));
    }

    @PreAuthorize(ADMIN)
    @PostMapping("/conversations/{id}/takeover")
    public ApiResponse<Conversation> takeover(@PathVariable String id) {
        return ok(service.takeover(id));
    }

    @PreAuthorize(STAFF)
    @PostMapping("/conversations/{id}/close")
    public ApiResponse<Conversation> close(@PathVariable String id) {
        return ok(service.close(id));
    }

    @GetMapping("/conversations/{id}/messages")
    public ApiResponse<List<ChatMessage>> history(@PathVariable String id) {
        return ok(service.history(id));
    }

    @PostMapping("/messages")
    public ApiResponse<ChatMessage> send(@RequestBody @Valid ChatMessageRequest request) {
        return ok(service.send(request));
    }

    private <T> ApiResponse<T> ok(T results) {
        return ApiResponse.<T>builder()
                .results(results)
                .build();
    }
}
