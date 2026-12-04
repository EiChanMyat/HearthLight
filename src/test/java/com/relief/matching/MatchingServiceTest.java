package com.relief.matching;

import com.relief.request.AidRequest;
import com.relief.request.Category;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MatchingServiceTest {
    private final MatchingProperties props = new MatchingProperties(0.55, 0.25, 72, 0.20, 50);
    private final MatchingService service = new MatchingService(null, props); // pure scoring needs no repository

    private AidRequest request(int urgency, Instant createdAt) {
        AidRequest r = new AidRequest();
        r.setCategory(Category.FOOD);
        r.setQuantity(10);
        r.setUrgency(urgency);
        r.setLat(16.80);
        r.setLng(96.15);
        r.setCreatedAt(createdAt);
        return r;
    }

    @Test
    void moreUrgentRequestHasHigherPriority() {
        Instant now = Instant.now();
        assertTrue(service.priority(request(5, now), now) > service.priority(request(2, now), now));
    }

    @Test
    void moreAffectedPeopleRankHigherAtSameUrgency() {
        Instant now = Instant.now();
        AidRequest big = request(3, now);
        big.setPeopleAffected(12);
        AidRequest small = request(3, now);
        small.setPeopleAffected(2);
        assertTrue(service.priority(big, now) > service.priority(small, now));
    }

    @Test
    void singlePersonAddsNoPeopleBoost() {
        Instant now = Instant.now();
        AidRequest one = request(3, now);
        one.setPeopleAffected(1);
        assertEquals(0.55 * 0.6, service.priority(one, now), 1e-9);
    }

    @Test
    void criticalRequestStillBeatsLargeButLessUrgentOne() {
        Instant now = Instant.now();
        AidRequest critical = request(5, now);
        critical.setPeopleAffected(1);
        AidRequest crowd = request(3, now);
        crowd.setPeopleAffected(500); // capped, so it cannot grow without limit
        assertTrue(service.priority(critical, now) > service.priority(crowd, now));
    }

    @Test
    void longWaitCanOutweighSmallUrgencyGap() {
        Instant now = Instant.now();
        AidRequest waitedLong = request(3, now.minus(72, ChronoUnit.HOURS));
        AidRequest fresh = request(4, now);
        assertTrue(service.priority(waitedLong, now) > service.priority(fresh, now));
    }
}
