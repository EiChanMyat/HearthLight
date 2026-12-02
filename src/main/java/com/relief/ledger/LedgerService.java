package com.relief.ledger;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LedgerService {
    static final String GENESIS = "0".repeat(64);

    public record VerifyResult(boolean valid, Long brokenAtId, int checked) {}

    private final LedgerRepository repo;

    @Transactional
    public LedgerEntry append(String type, Long refId, BigDecimal amount, String payload) {
        String prev = repo.findTopByOrderByIdDesc().map(LedgerEntry::getHash).orElse(GENESIS);

        LedgerEntry e = new LedgerEntry();
        e.setType(type);
        e.setRefId(refId);
        e.setAmount(amount.setScale(2, RoundingMode.HALF_UP));
        e.setPayload(payload);
        e.setPrevHash(prev);
        e.setCreatedAt(Instant.now().truncatedTo(ChronoUnit.MILLIS)); // stable across DB round-trips
        e.setHash(computeHash(e));
        return repo.save(e);
    }

    /** Recomputes the whole chain and reports the first entry that does not match. */
    @Transactional(readOnly = true)
    public VerifyResult verify() {
        String prev = GENESIS;
        int checked = 0;
        for (LedgerEntry e : repo.findAllByOrderByIdAsc()) {
            checked++;
            if (!e.getPrevHash().equals(prev) || !e.getHash().equals(computeHash(e))) {
                return new VerifyResult(false, e.getId(), checked);
            }
            prev = e.getHash();
        }
        return new VerifyResult(true, null, checked);
    }

    @Transactional(readOnly = true)
    public List<LedgerEntry> list() {
        return repo.findAllByOrderByIdAsc();
    }

    static String computeHash(LedgerEntry e) {
        String input = String.join("|",
                e.getPrevHash(),
                e.getType(),
                String.valueOf(e.getRefId()),
                e.getAmount().toPlainString(),
                e.getPayload(),
                String.valueOf(e.getCreatedAt().toEpochMilli()));
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
