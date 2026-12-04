package com.relief.matching;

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

/** Decides which verified request a coordinator should look at first. (Stock is handled by InventoryService.) */
@Service
@RequiredArgsConstructor
public class MatchingService {

    private final AidRequestRepository requests;
    private final MatchingProperties props;

    /**
     * How soon should this request be handled? Urgency, plus a waiting-time boost so nobody starves,
     * plus a smaller boost for how many people are affected. People use a log scale so that
     * 2 vs 12 people matters a lot, while 400 vs 500 barely changes anything. One person adds nothing.
     */
    public double priority(AidRequest r, Instant now) {
        double urgency = r.getUrgency() / 5.0;
        double hoursWaiting = Duration.between(r.getCreatedAt(), now).toHours();
        double waiting = Math.min(1.0, hoursWaiting / props.maxWaitHours());
        double people = props.maxPeople() > 1
                ? Math.min(1.0, Math.log(Math.max(1, r.getPeopleAffected())) / Math.log(props.maxPeople()))
                : 0.0;
        return props.urgencyWeight() * urgency + props.waitingWeight() * waiting + props.peopleWeight() * people;
    }

    @Transactional(readOnly = true)
    public List<AidRequest> priorityQueue() {
        Instant now = Instant.now();
        return requests.findByStatus(RequestStatus.VERIFIED).stream()
                .sorted(Comparator.comparingDouble((AidRequest r) -> priority(r, now)).reversed())
                .toList();
    }
}
