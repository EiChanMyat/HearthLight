package com.relief.matching;

import com.relief.common.GeoUtils;
import com.relief.donation.Donation;
import com.relief.donation.DonationRepository;
import com.relief.request.AidRequest;
import com.relief.request.AidRequestRepository;
import com.relief.request.RequestStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
public class MatchingService {

    public record Candidate(Donation donation, double score, double distanceKm) {}

    private final AidRequestRepository requests;
    private final DonationRepository donations;
    private final MatchingProperties props;

    /** How soon should this request be handled? Urgency plus a waiting-time boost so nobody starves. */
    public double priority(AidRequest r, Instant now) {
        double urgency = r.getUrgency() / 5.0;
        double hoursWaiting = Duration.between(r.getCreatedAt(), now).toHours();
        double waiting = Math.min(1.0, hoursWaiting / props.maxWaitHours());
        return props.urgencyWeight() * urgency + props.waitingWeight() * waiting;
    }

    /** How good is this donation for this request? Closer and better stocked scores higher (0..1). */
    public double score(AidRequest r, Donation d) {
        double km = GeoUtils.haversineKm(r.getLat(), r.getLng(), d.getLat(), d.getLng());
        double distance = Math.max(0.0, 1.0 - km / props.maxDistanceKm());
        double availability = Math.min(1.0, (double) d.getQuantityAvailable() / Math.max(1, r.getQuantity()));
        return props.distanceWeight() * distance + props.availabilityWeight() * availability;
    }

    @Transactional(readOnly = true)
    public List<AidRequest> priorityQueue() {
        Instant now = Instant.now();
        return requests.findByStatus(RequestStatus.VERIFIED).stream()
                .sorted(Comparator.comparingDouble((AidRequest r) -> priority(r, now)).reversed())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Candidate> rank(Long requestId) {
        AidRequest r = requests.findById(requestId)
                .orElseThrow(() -> new NoSuchElementException("Request " + requestId));
        return donations.findByCategoryAndQuantityAvailableGreaterThan(r.getCategory(), 0).stream()
                .map(d -> new Candidate(d, score(r, d),
                        GeoUtils.haversineKm(r.getLat(), r.getLng(), d.getLat(), d.getLng())))
                .filter(c -> c.distanceKm() <= props.maxDistanceKm())
                .sorted(Comparator.comparingDouble(Candidate::score).reversed())
                .toList();
    }

    /** Takes stock from a donation. @Version on Donation makes concurrent reservations fail safely. */
    @Transactional
    public void reserve(Long donationId, int quantity) {
        Donation d = donations.findById(donationId)
                .orElseThrow(() -> new NoSuchElementException("Donation " + donationId));
        if (d.getQuantityAvailable() < quantity) {
            throw new IllegalStateException("Not enough stock in donation " + donationId);
        }
        d.setQuantityAvailable(d.getQuantityAvailable() - quantity);
        donations.save(d);
    }
}
