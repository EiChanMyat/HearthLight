package com.relief.inventory;

import com.relief.auth.CurrentUser;
import com.relief.chat.ChatService;
import com.relief.donation.Donation;
import com.relief.request.AidRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.NoSuchElementException;

/** Coordinator-only (everything under /api/admin is, see SecurityConfig). */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class InventoryController {
    private final InventoryService inventory;
    private final ChatService chat;

    public record ReceiveBody(Integer quantity) {}

    public record SendBody(Integer quantity, Boolean complete) {}

    @GetMapping("/inventory")
    public List<InventoryService.StockRow> stock() {
        return inventory.stock();
    }

    // synchronized: the whole call, including the database commit, runs one at a time,
    // so two coordinators cannot send the same last items to two different requests.

    @PostMapping("/donations/{id}/confirm")
    public Donation confirm(@PathVariable Long id) {
        synchronized (inventory) {
            Donation d = inventory.confirm(id);
            chat.donationConfirmed(d);
            return d;
        }
    }

    @PostMapping("/donations/{id}/reject")
    public Donation reject(@PathVariable Long id) {
        synchronized (inventory) {
            Donation d = inventory.reject(id);
            chat.donationRejected(d);
            return d;
        }
    }

    @PostMapping("/donations/{id}/receive")
    public Donation receive(@PathVariable Long id, @RequestBody(required = false) ReceiveBody body) {
        synchronized (inventory) {
            Donation d = inventory.receive(id, body == null ? null : body.quantity());
            chat.donationReceived(d);
            return d;
        }
    }

    @PostMapping("/donations/{id}/not-received")
    public Donation notReceived(@PathVariable Long id) {
        synchronized (inventory) {
            Donation d = inventory.markNotReceived(id);
            chat.donationNotReceived(d);
            return d;
        }
    }

    @PostMapping("/requests/{id}/send")
    public AidRequest send(@PathVariable Long id, @RequestBody(required = false) SendBody body,
                           @AuthenticationPrincipal Jwt jwt) {
        synchronized (inventory) {
            Integer quantity = body == null ? null : body.quantity();
            boolean complete = body == null || body.complete() == null || body.complete();
            AidRequest r = inventory.send(id, quantity, complete, CurrentUser.id(jwt));
            chat.aidSent(r);
            return r;
        }
    }

    @ExceptionHandler(IllegalStateException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    String conflict(IllegalStateException e) { return e.getMessage(); }

    @ExceptionHandler(NoSuchElementException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    String notFound(NoSuchElementException e) { return e.getMessage(); }
}
