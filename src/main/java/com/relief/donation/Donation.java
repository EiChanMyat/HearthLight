package com.relief.donation;

import com.relief.request.Category;
import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "donations")
@Getter
@Setter
public class Donation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long donorId;

    @NotNull
    @Enumerated(EnumType.STRING)
    private Category category;

    @Min(1)
    private int quantityAvailable;

    private double lat;
    private double lng;

    /** Address detected from the map position (editable by the user). */
    @Size(max = 300)
    private String address;

    /** Extra details typed by the user: house number, floor, landmark. */
    @Size(max = 300)
    private String addressNote;

    /** When it was offered, and how much was offered at the start (quantityAvailable goes down as stock is reserved). Empty on older rows. */
    private Instant createdAt;

    private Integer quantityOffered;

    /** Optimistic locking: two coordinators reserving the same stock at once -> one gets an exception. */
    @Version
    private Long version;
}
