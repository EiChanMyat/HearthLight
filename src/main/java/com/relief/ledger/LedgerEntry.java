package com.relief.ledger;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Immutable;

import java.math.BigDecimal;
import java.time.Instant;

/** Append-only: @Immutable tells Hibernate to ignore updates to this entity. */
@Entity
@Immutable
@Table(name = "ledger_entries")
@Getter
@Setter
public class LedgerEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String type;
    private Long refId;

    @Column(precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(length = 2000)
    private String payload;

    @Column(length = 64)
    private String prevHash;

    @Column(length = 64)
    private String hash;

    private Instant createdAt;
}
