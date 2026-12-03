package com.relief.matching;

import com.relief.donation.Donation;
import com.relief.donation.DonationRepository;
import com.relief.ledger.LedgerService;
import com.relief.request.AidRequest;
import com.relief.request.AidRequestRepository;
import com.relief.request.AidRequestService;
import com.relief.request.RequestStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.NoSuchElementException;

/** Connects a VERIFIED request to a donation: reserves stock, writes the ledger, moves status to MATCHED. */
@Service
@RequiredArgsConstructor
public class AllocationService {
    private final AidRequestRepository requests;
    private final DonationRepository donations;
    private final MatchingService matching;
    private final AidRequestService requestService;
    private final LedgerService ledger;
    private final AllocationRepository allocations;

    @Transactional
    public AidRequest allocate(Long requestId, Long donationId) {
        AidRequest r = requests.findById(requestId)
                .orElseThrow(() -> new NoSuchElementException("Request " + requestId));
        if (r.getStatus() != RequestStatus.VERIFIED) {
            throw new IllegalStateException("Request must be VERIFIED before allocation (it is " + r.getStatus() + ")");
        }
        Donation d = donations.findById(donationId)
                .orElseThrow(() -> new NoSuchElementException("Donation " + donationId));
        if (d.getCategory() != r.getCategory()) {
            throw new IllegalStateException("Donation category does not match the request");
        }
        int qty = Math.min(d.getQuantityAvailable(), r.getQuantity());
        if (qty <= 0) {
            throw new IllegalStateException("Donation has no stock left");
        }
        matching.reserve(donationId, qty);
        Allocation a = new Allocation();
        a.setRequestId(requestId);
        a.setDonationId(donationId);
        a.setQuantity(qty);
        allocations.save(a);
        ledger.append("ALLOCATION", requestId, BigDecimal.valueOf(qty),
                "{\"donationId\":" + donationId + ",\"quantity\":" + qty + "}");
        return requestService.changeStatus(requestId, RequestStatus.MATCHED);
    }
}
