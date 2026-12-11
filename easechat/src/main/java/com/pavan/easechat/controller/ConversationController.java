
package com.pavan.easechat.controller;

import com.pavan.easechat.dto.CreateConversationRequest;
import com.pavan.easechat.dto.ConversationResponse;
import com.pavan.easechat.entity.Conversation;
import com.pavan.easechat.entity.User;
import com.pavan.easechat.service.ConversationService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/conversations")
public class ConversationController {

    private final ConversationService conversationService;

    public ConversationController(ConversationService conversationService) {
        this.conversationService = conversationService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Long> createConversation(
            @Valid @RequestBody CreateConversationRequest request,
            Authentication authentication) {

        User currentUser = (User) authentication.getPrincipal();

        Conversation conversation = conversationService.createConversation(
                currentUser.getId(),
                request.getParticipantId()
        );

        return Map.of("conversationId", conversation.getId());
    }

    @GetMapping
    public List<ConversationResponse> getMyConversations(
            Authentication authentication) {

        User currentUser = (User) authentication.getPrincipal();

        return conversationService.getUserConversations(
                currentUser.getId()
        );
    }
}
