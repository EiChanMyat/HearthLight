package com.relief.request;

import org.junit.jupiter.api.Test;

import static com.relief.request.RequestStatus.*;
import static org.junit.jupiter.api.Assertions.*;

class RequestStatusTest {
    @Test
    void allowsNormalFlow() {
        assertTrue(SUBMITTED.canMoveTo(VERIFIED));
        assertTrue(VERIFIED.canMoveTo(MATCHED));
        assertTrue(MATCHED.canMoveTo(IN_TRANSIT));
        assertTrue(IN_TRANSIT.canMoveTo(DELIVERED));
    }

    @Test
    void blocksSkippingSteps() {
        assertFalse(SUBMITTED.canMoveTo(DELIVERED));
        assertFalse(VERIFIED.canMoveTo(IN_TRANSIT));
    }

    @Test
    void finalStatesStayFinal() {
        assertTrue(DELIVERED.allowedNext().isEmpty());
        assertTrue(REJECTED.allowedNext().isEmpty());
        assertTrue(CANCELLED.allowedNext().isEmpty());
    }
}
