
package com.pavan.easechat.repository;

import com.pavan.easechat.entity.Conversation;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ConversationRepository
        extends JpaRepository<Conversation, Long> {

    @EntityGraph(attributePaths = "participants")
    Optional<Conversation> findWithParticipantsById(Long id);

    @EntityGraph(attributePaths = "participants")
    List<Conversation> findDistinctByParticipants_Id(Long userId);
}
