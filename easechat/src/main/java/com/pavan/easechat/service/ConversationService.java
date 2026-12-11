
package com.pavan.easechat.service;

import com.pavan.easechat.dto.ConversationResponse;
import com.pavan.easechat.entity.Conversation;
import com.pavan.easechat.entity.User;
import com.pavan.easechat.repository.ConversationRepository;
import com.pavan.easechat.repository.UserRepository;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
public class ConversationService {

    private final ConversationRepository conversationRepository;
    private final UserRepository userRepository;

    public ConversationService(
            ConversationRepository conversationRepository,
            UserRepository userRepository) {

        this.conversationRepository = conversationRepository;
        this.userRepository = userRepository;
    }

    public Conversation createConversation(Long firstUserId, Long secondUserId) {

        User firstUser = userRepository.findById(firstUserId)
                .orElseThrow(() -> new RuntimeException("First user not found"));

        User secondUser = userRepository.findById(secondUserId)
                .orElseThrow(() -> new RuntimeException("Second user not found"));

        if (firstUserId.equals(secondUserId)) {
            throw new RuntimeException("You cannot create a conversation with yourself");
        }

        Conversation conversation = new Conversation();

        conversation.setParticipants(Set.of(firstUser, secondUser));

        return conversationRepository.save(conversation);
    }

    public List<ConversationResponse> getUserConversations(Long userId) {

        List<Conversation> conversations =
                conversationRepository.findDistinctByParticipants_Id(userId);

        return conversations.stream()
                .map(conversation -> {

                    User otherParticipant = conversation.getParticipants()
                            .stream()
                            .filter(user -> !user.getId().equals(userId))
                            .findFirst()
                            .orElseThrow(() ->
                                    new RuntimeException("Other participant not found"));

                    return new ConversationResponse(
                            conversation.getId(),
                            otherParticipant.getId(),
                            otherParticipant.getUsername(),
                            conversation.getCreatedAt()
                    );
                })
                .toList();
    }
}
