package com.relief.chat;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/**
 * One chat message. Every chat is between a coordinator and ONE donor or requester, so a message belongs to that
 * person's thread (userId). Donors and requesters never share a thread with each other.
 */
@Entity
@Table(name = "chat_messages", indexes = @Index(name = "idx_chat_user", columnList = "userId"))
@Getter
@Setter
public class ChatMessage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** The donor or requester this thread belongs to. */
    @Column(nullable = false)
    private Long userId;

    /** Who wrote it (the same as userId, or the coordinator's id). */
    private Long senderId;

    @Column(length = 100)
    private String senderName;

    /** True when a coordinator wrote it, false when the donor or requester did. */
    private boolean fromCoordinator;

    @Column(nullable = false, length = 1000)
    private String body;

    private Instant createdAt = Instant.now();

    /** When the other side first saw it. Empty means unread. */
    private Instant readAt;
}
