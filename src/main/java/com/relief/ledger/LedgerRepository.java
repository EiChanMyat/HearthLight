package com.relief.ledger;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Extends the bare Repository (not JpaRepository) on purpose:
 * there is no delete or update method to call by accident.
 */
public interface LedgerRepository extends Repository<LedgerEntry, Long> {
    LedgerEntry save(LedgerEntry entry);

    /** Locked so two concurrent appends cannot both chain onto the same previous entry. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<LedgerEntry> findTopByOrderByIdDesc();

    List<LedgerEntry> findAllByOrderByIdAsc();
}
