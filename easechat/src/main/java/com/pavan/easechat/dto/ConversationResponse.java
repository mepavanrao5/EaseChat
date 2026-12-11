
package com.pavan.easechat.dto;

import java.time.LocalDateTime;

public class ConversationResponse {

    private Long conversationId;
    private Long participantId;
    private String participantUsername;
    private LocalDateTime createdAt;

    public ConversationResponse(
            Long conversationId,
            Long participantId,
            String participantUsername,
            LocalDateTime createdAt) {

        this.conversationId = conversationId;
        this.participantId = participantId;
        this.participantUsername = participantUsername;
        this.createdAt = createdAt;
    }

    public Long getConversationId() {
        return conversationId;
    }

    public Long getParticipantId() {
        return participantId;
    }

    public String getParticipantUsername() {
        return participantUsername;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
