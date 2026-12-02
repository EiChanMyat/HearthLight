package com.relief.request;

import java.util.EnumSet;
import java.util.Set;

/** The request lifecycle as an explicit state machine. */
public enum RequestStatus {
    SUBMITTED, VERIFIED, MATCHED, IN_TRANSIT, DELIVERED, REJECTED, CANCELLED;

    public Set<RequestStatus> allowedNext() {
        return switch (this) {
            case SUBMITTED -> EnumSet.of(VERIFIED, REJECTED, CANCELLED);
            case VERIFIED -> EnumSet.of(MATCHED, CANCELLED);
            case MATCHED -> EnumSet.of(IN_TRANSIT, VERIFIED, CANCELLED);
            case IN_TRANSIT -> EnumSet.of(DELIVERED);
            default -> EnumSet.noneOf(RequestStatus.class); // DELIVERED, REJECTED, CANCELLED are final
        };
    }

    public boolean canMoveTo(RequestStatus next) {
        return allowedNext().contains(next);
    }
}
