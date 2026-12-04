package com.relief.donation;

import com.relief.ledger.LedgerService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DonationService {
    private final DonationRepository repo;
    private final LedgerService ledger;

    @Transactional
    public Donation create(Donation d) {
        d.setId(null);
        d.setVersion(null);
        d.setCreatedAt(Instant.now());
        d.setQuantityOffered(d.getQuantityAvailable());
        d.setStatus(DonationStatus.OFFERED); // never trust these from the browser
        d.setQuantityReceived(null);
        d.setReceivedAt(null);
        Donation saved = repo.save(d);
        // Amount 0: an offer is a promise, not stock. Stock enters the ledger when a coordinator confirms arrival.
        ledger.append("DONATION_OFFERED", saved.getId(), BigDecimal.ZERO,
                "{\"category\":\"" + saved.getCategory() + "\",\"offered\":" + saved.getQuantityAvailable() + "}");
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Donation> list() {
        return repo.findAll();
    }

    /** Only the donations this person offered. */
    @Transactional(readOnly = true)
    public List<Donation> listFor(Long donorId) {
        return repo.findByDonorId(donorId);
    }
}
