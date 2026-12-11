
package com.pavan.easechat.config;

import com.pavan.easechat.entity.Conversation;
import com.pavan.easechat.entity.User;
import com.pavan.easechat.repository.ConversationRepository;
import com.pavan.easechat.repository.UserRepository;
import com.pavan.easechat.service.JwtService;
import org.springframework.security.core.Authentication;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class WebSocketAuthInterceptor implements ChannelInterceptor {

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final ConversationRepository conversationRepository;

    public WebSocketAuthInterceptor(
            JwtService jwtService,
            UserRepository userRepository,
            ConversationRepository conversationRepository) {

        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.conversationRepository = conversationRepository;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {

        StompHeaderAccessor accessor =
                MessageHeaderAccessor.getAccessor(
                        message, StompHeaderAccessor.class);

        if (accessor == null) {
            return message;
        }

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {

            String authHeader =
                    accessor.getFirstNativeHeader("Authorization");

            if (authHeader == null ||
                    !authHeader.startsWith("Bearer ")) {
                throw new AccessDeniedException("Missing JWT token");
            }

            String token = authHeader.substring(7);
            String email = jwtService.extractEmail(token);

            User user = userRepository.findByEmail(email)
                    .orElseThrow(() ->
                            new AccessDeniedException("User not found"));

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                            user, null, List.of());

            accessor.setUser(authentication);
        }

        if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {

            String destination = accessor.getDestination();

            if (destination == null ||
                    !destination.matches(
                            "/topic/conversations/\\d+")) {
                throw new AccessDeniedException(
                        "Invalid subscription destination");
            }

            Authentication authentication = (Authentication) accessor.getUser();
            User user = (User) authentication.getPrincipal();

            Long conversationId = Long.parseLong(
                    destination.substring(
                            "/topic/conversations/".length()));

            Conversation conversation = conversationRepository
                    .findWithParticipantsById(conversationId)
                    .orElseThrow(() ->
                            new AccessDeniedException("Conversation not found"));

            boolean isParticipant = conversation.getParticipants()
                    .stream()
                    .anyMatch(participant ->
                            participant.getId().equals(user.getId()));

            if (!isParticipant) {
                throw new AccessDeniedException(
                        "You cannot access this conversation");
            }
        }

        return message;
    }
}
