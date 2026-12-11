
package com.pavan.easechat.controller;

import com.pavan.easechat.dto.MessageResponse;
import com.pavan.easechat.dto.SendMessageRequest;
import com.pavan.easechat.entity.Message;
import com.pavan.easechat.entity.User;
import com.pavan.easechat.service.MessageService;

import jakarta.validation.Valid;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/conversations/{conversationId}/messages")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @PostMapping
    public MessageResponse sendMessage(
            @PathVariable Long conversationId,
            @Valid @RequestBody SendMessageRequest request,
            Authentication authentication) {

        User currentUser = (User) authentication.getPrincipal();

        Message message = messageService.sendMessage(
                conversationId,
                currentUser.getEmail(),
                request.getContent()
        );

        return toResponse(message);
    }

    @GetMapping
    public List<MessageResponse> getMessages(
            @PathVariable Long conversationId,
            Authentication authentication) {

        User currentUser = (User) authentication.getPrincipal();

        List<Message> messages = messageService.getMessages(
                conversationId,
                currentUser.getEmail()
        );

        return messages.stream()
                .map(this::toResponse)
                .toList();
    }

    private MessageResponse toResponse(Message message) {
        return new MessageResponse(
                message.getId(),
                message.getContent(),
                message.getTranslatedContent(),
                message.getSender().getUsername(),
                message.getSentAt()
        );
    }
}
