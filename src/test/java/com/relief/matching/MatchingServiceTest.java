package com.relief.matching;

import com.relief.donation.Donation;
import com.relief.request.AidRequest;
import com.relief.request.Category;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.assertTrue;

class MatchingServiceTest {
    private final MatchingProperties props = new MatchingProperties(0.7, 0.3, 0.6, 0.4, 50, 72);
    private final MatchingService service = new MatchingService(null, null, props); // pure scoring needs no repos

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

    private Donation donation(double lat, double lng, int qty) {
        Donation d = new Donation();
        d.setCategory(Category.FOOD);
        d.setQuantityAvailable(qty);
        d.setLat(lat);
        d.setLng(lng);
        return d;
    }

    @Test
    void closerDonationScoresHigher() {
        AidRequest r = request(3, Instant.now());
        Donation near = donation(16.81, 96.16, 10);
        Donation far = donation(17.20, 96.50, 10);
        assertTrue(service.score(r, near) > service.score(r, far));
    }

    @Test
    void largerStockScoresHigherAtSameDistance() {
        AidRequest r = request(3, Instant.now());
        assertTrue(service.score(r, donation(16.81, 96.16, 10)) > service.score(r, donation(16.81, 96.16, 2)));
    }

    @Test
    void moreUrgentRequestHasHigherPriority() {
        Instant now = Instant.now();
        assertTrue(service.priority(request(5, now), now) > service.priority(request(2, now), now));
    }

    @Test
    void longWaitCanOutweighSmallUrgencyGap() {
        Instant now = Instant.now();
        AidRequest waitedLong = request(3, now.minus(72, ChronoUnit.HOURS));
        AidRequest fresh = request(4, now);
        assertTrue(service.priority(waitedLong, now) > service.priority(fresh, now));
    }
}
