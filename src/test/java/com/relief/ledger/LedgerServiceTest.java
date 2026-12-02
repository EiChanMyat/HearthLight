package com.relief.ledger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LedgerServiceTest {
    private final List<LedgerEntry> store = new ArrayList<>();
    private LedgerService service;

    @BeforeEach
    void setUp() {
        LedgerRepository repo = mock(LedgerRepository.class);
        when(repo.save(any())).thenAnswer(inv -> {
            LedgerEntry e = inv.getArgument(0);
            e.setId((long) store.size() + 1);
            store.add(e);
            return e;
        });
        when(repo.findTopByOrderByIdDesc()).thenAnswer(inv ->
                store.isEmpty() ? Optional.empty() : Optional.of(store.get(store.size() - 1)));
        when(repo.findAllByOrderByIdAsc()).thenAnswer(inv -> new ArrayList<>(store));
        service = new LedgerService(repo);
    }

    @Test
    void firstEntryChainsToGenesis() {
        LedgerEntry e = service.append("DONATION", 1L, new BigDecimal("50"), "{}");
        assertEquals(LedgerService.GENESIS, e.getPrevHash());
    }

    @Test
    void untouchedChainVerifies() {
        service.append("DONATION", 1L, new BigDecimal("50"), "{}");
        service.append("DONATION", 2L, new BigDecimal("75.50"), "{}");
        service.append("DELIVERY", 1L, BigDecimal.ZERO, "{}");
        assertTrue(service.verify().valid());
    }

    @Test
    void tamperingIsDetectedAtTheEditedEntry() {
        service.append("DONATION", 1L, new BigDecimal("50"), "{}");
        service.append("DONATION", 2L, new BigDecimal("75.50"), "{\"to\":\"clinic\"}");
        service.append("DELIVERY", 1L, BigDecimal.ZERO, "{}");

        store.get(1).setPayload("{\"to\":\"somewhere else\"}"); // someone edits history

        LedgerService.VerifyResult result = service.verify();
        assertFalse(result.valid());
        assertEquals(2L, result.brokenAtId());
    }
}
