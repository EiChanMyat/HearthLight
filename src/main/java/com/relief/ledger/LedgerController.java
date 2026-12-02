package com.relief.ledger;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/ledger")
@RequiredArgsConstructor
public class LedgerController {
    private final LedgerService ledger;

    @GetMapping
    public List<LedgerEntry> list() {
        return ledger.list();
    }

    @GetMapping("/verify")
    public LedgerService.VerifyResult verify() {
        return ledger.verify();
    }
}
