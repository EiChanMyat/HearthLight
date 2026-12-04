package com.relief.chat;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    /** Oldest first. Pass 0 to get the whole thread. */
    List<ChatMessage> findByUserIdAndIdGreaterThanOrderByIdAsc(Long userId, Long afterId);

    Optional<ChatMessage> findTopByUserIdOrderByIdDesc(Long userId);

    /** Messages from the donor or requester that no coordinator has opened yet. */
    List<ChatMessage> findByFromCoordinatorFalseAndReadAtIsNull();

    long countByFromCoordinatorFalseAndReadAtIsNull();

    /** Messages from coordinators that this person has not opened yet. */
    long countByUserIdAndFromCoordinatorTrueAndReadAtIsNull(Long userId);
}
