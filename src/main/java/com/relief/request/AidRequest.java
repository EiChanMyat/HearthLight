package com.relief.request;

import jakarta.persistence.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "aid_requests")
@Getter
@Setter
public class AidRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long requesterId;

    @NotNull
    @Enumerated(EnumType.STRING)
    private Category category;

    @Min(1)
    private int quantity;

    @Min(1) @Max(5)
    private int urgency; // 1 (low) to 5 (critical)

    private double lat;
    private double lng;

    /** Address detected from the map position (editable by the user). */
    @Size(max = 300)
    private String address;

    /** Extra details typed by the user: house number, floor, landmark. */
    @Size(max = 300)
    private String addressNote;

    @Enumerated(EnumType.STRING)
    private RequestStatus status = RequestStatus.SUBMITTED;

    private Instant createdAt = Instant.now();
}
