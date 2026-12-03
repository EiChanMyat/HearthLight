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
        Donation saved = repo.save(d);
        ledger.append("DONATION_RECEIVED", saved.getId(), BigDecimal.valueOf(saved.getQuantityAvailable()),
                "{\"category\":\"" + saved.getCategory() + "\"}");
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
