package com.relief.request;

import com.relief.ledger.LedgerService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
public class AidRequestService {
    private final AidRequestRepository repo;
    private final LedgerService ledger;

    @Transactional
    public AidRequest create(AidRequest r) {
        r.setId(null);
        r.setQuantitySent(0); // never trust this from the browser
        if (r.getSituation() == null) r.setSituation(Situation.OTHER);
        r.setStatus(RequestStatus.SUBMITTED);
        r.setCreatedAt(Instant.now());
        AidRequest saved = repo.save(r);
        ledger.append("REQUEST_CREATED", saved.getId(), BigDecimal.ZERO,
                "{\"category\":\"" + saved.getCategory() + "\",\"quantity\":" + saved.getQuantity()
                        + ",\"situation\":\"" + saved.getSituation() + "\",\"peopleAffected\":" + saved.getPeopleAffected() + "}");
        return saved;
    }

    @Transactional(readOnly = true)
    public List<AidRequest> list() {
        return repo.findAll();
    }

    /** Only the requests this person created. */
    @Transactional(readOnly = true)
    public List<AidRequest> listFor(Long requesterId) {
        return repo.findByRequesterId(requesterId);
    }

    @Transactional(readOnly = true)
    public AidRequest get(Long id) {
        return repo.findById(id).orElseThrow(() -> new NoSuchElementException("Request " + id));
    }

    @Transactional
    public AidRequest changeStatus(Long id, RequestStatus next) {
        AidRequest r = repo.findById(id).orElseThrow(() -> new NoSuchElementException("Request " + id));
        if (!r.getStatus().canMoveTo(next)) {
            throw new IllegalStateException("Cannot move request from " + r.getStatus() + " to " + next);
        }
        RequestStatus previous = r.getStatus();
        r.setStatus(next);
        AidRequest saved = repo.save(r);
        ledger.append("REQUEST_STATUS", id, BigDecimal.ZERO,
                "{\"from\":\"" + previous + "\",\"to\":\"" + next + "\"}");
        return saved;
    }
}
