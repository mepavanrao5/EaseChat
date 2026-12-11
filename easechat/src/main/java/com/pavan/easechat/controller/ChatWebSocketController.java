
package com.pavan.easechat.controller;

import com.pavan.easechat.dto.SendMessageRequest;
import com.pavan.easechat.dto.MessageResponse;
import com.pavan.easechat.entity.Message;
import com.pavan.easechat.entity.User;
import com.pavan.easechat.service.MessageService;

import jakarta.validation.Valid;

import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

@Controller
public class ChatWebSocketController {

    private final MessageService messageService;
    private final SimpMessagingTemplate messagingTemplate;

    public ChatWebSocketController(
            MessageService messageService,
            SimpMessagingTemplate messagingTemplate) {

        this.messageService = messageService;
        this.messagingTemplate = messagingTemplate;
    }

    @MessageMapping("/chat/{conversationId}")
    public void sendMessage(
            @DestinationVariable Long conversationId,
            @Valid SendMessageRequest request,
            Authentication authentication) {

        User currentUser = (User) authentication.getPrincipal();

        Message message = messageService.sendMessage(
                conversationId,
                currentUser.getEmail(),
                request.getContent()
        );

        MessageResponse response = new MessageResponse(
                message.getId(),
                message.getContent(),
                message.getTranslatedContent(),
                message.getSender().getUsername(),
                message.getSentAt()
        );

        messagingTemplate.convertAndSend(
                "/topic/conversations/" + conversationId,
                response
        );
    }
}
