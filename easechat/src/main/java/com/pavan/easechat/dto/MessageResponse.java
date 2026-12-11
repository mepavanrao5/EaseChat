
package com.pavan.easechat.dto;

import java.time.LocalDateTime;

public class MessageResponse {

    private Long id;
    private String content;
    private String translatedContent;
    private String senderUsername;
    private LocalDateTime sentAt;

    // Existing constructor — keeps current code compatible
    public MessageResponse(
            Long id,
            String content,
            String senderUsername,
            LocalDateTime sentAt) {

        this(id, content, null, senderUsername, sentAt);
    }

    // Constructor with translated content
    public MessageResponse(
            Long id,
            String content,
            String translatedContent,
            String senderUsername,
            LocalDateTime sentAt) {

        this.id = id;
        this.content = content;
        this.translatedContent = translatedContent;
        this.senderUsername = senderUsername;
        this.sentAt = sentAt;
    }

    public Long getId() {
        return id;
    }

    public String getContent() {
        return content;
    }

    public String getTranslatedContent() {
        return translatedContent;
    }

    public String getSenderUsername() {
        return senderUsername;
    }

    public LocalDateTime getSentAt() {
        return sentAt;
    }
}
