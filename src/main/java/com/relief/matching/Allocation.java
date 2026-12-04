package com.relief.matching;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/** One assignment of a donation's stock to a request. Lets a coordinator see what went where. */
@Entity
@Table(name = "allocations")
@Getter
@Setter
public class Allocation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long requestId;

    private Long donationId;

    private int quantity;

    private Instant createdAt = Instant.now();
}
