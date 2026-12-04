package com.relief.admin;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/** A coordinator's record of contacting the person behind a request or donation (for example: "called, confirmed"). */
@Entity
@Table(name = "contact_notes")
@Getter
@Setter
public class ContactNote {
    public enum Outcome {
        CONFIRMED, NO_ANSWER, SUSPICIOUS, NOTE
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** "REQUEST" or "DONATION". */
    @Column(nullable = false, length = 20)
    private String targetType;

    private Long targetId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Outcome outcome;

    @Column(length = 500)
    private String note;

    private Long authorId;

    @Column(length = 100)
    private String authorName;

    private Instant createdAt = Instant.now();
}
