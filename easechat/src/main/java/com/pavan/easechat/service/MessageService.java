
package com.pavan.easechat.service;

import com.pavan.easechat.entity.Conversation;
import com.pavan.easechat.entity.Message;
import com.pavan.easechat.entity.User;
import com.pavan.easechat.repository.ConversationRepository;
import com.pavan.easechat.repository.MessageRepository;
import com.pavan.easechat.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MessageService {

    private final MessageRepository messageRepository;
    private final ConversationRepository conversationRepository;
    private final UserRepository userRepository;
    private final GeminiService geminiService;

    public MessageService(
            MessageRepository messageRepository,
            ConversationRepository conversationRepository,
            UserRepository userRepository,
            GeminiService geminiService) {

        this.messageRepository = messageRepository;
        this.conversationRepository = conversationRepository;
        this.userRepository = userRepository;
        this.geminiService = geminiService;
    }

    @Transactional
    public Message sendMessage(
            Long conversationId,
            String senderEmail,
            String content) {

        User sender = userRepository.findByEmail(senderEmail)
                .orElseThrow(() -> new RuntimeException("Sender not found"));

        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new RuntimeException("Conversation not found"));

        boolean isParticipant = conversation.getParticipants()
                .stream()
                .anyMatch(user -> user.getId().equals(sender.getId()));

        if (!isParticipant) {
            throw new RuntimeException("You are not a participant in this conversation");
        }

        // Find the other participant
        User receiver = conversation.getParticipants()
                .stream()
                .filter(user -> !user.getId().equals(sender.getId()))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Receiver not found"));

        // Get receiver's preferred language
        String targetLanguage = receiver.getPreferredLanguage();

        if (targetLanguage == null || targetLanguage.isBlank()) {
            targetLanguage = "English";
        }

        // Translate the message
        String translatedContent;

        try {
            translatedContent = geminiService.translateMessage(
                    content,
                    targetLanguage
            );
        } catch (Exception e) {
            // Do not block messaging if translation fails
            translatedContent = content;
        }

        // Save original and translated messages
        Message message = new Message();
        message.setContent(content);
        message.setTranslatedContent(translatedContent);
        message.setSender(sender);
        message.setConversation(conversation);

        return messageRepository.save(message);
    }

    @Transactional(readOnly = true)
    public List<Message> getMessages(
            Long conversationId,
            String requesterEmail) {

        User requester = userRepository.findByEmail(requesterEmail)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new RuntimeException("Conversation not found"));

        boolean isParticipant = conversation.getParticipants()
                .stream()
                .anyMatch(user -> user.getId().equals(requester.getId()));

        if (!isParticipant) {
            throw new RuntimeException("You are not a participant in this conversation");
        }

        return messageRepository.findByConversationIdOrderBySentAtAsc(conversationId);
    }
}
