package com.relief.inventory;

import com.relief.request.Category;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/** Items sent out of stock to one request. A negative quantity means the items were put back in stock. */
@Entity
@Table(name = "shipments")
@Getter
@Setter
public class Shipment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long requestId;

    @Enumerated(EnumType.STRING)
    private Category category;

    private int quantity;

    private Long sentBy;

    private Instant createdAt = Instant.now();
}
