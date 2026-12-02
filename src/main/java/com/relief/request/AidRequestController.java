package com.relief.request;

import com.relief.auth.CurrentUser;
import com.relief.matching.AllocationService;
import com.relief.matching.MatchingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/requests")
@RequiredArgsConstructor
public class AidRequestController {
    private final AidRequestService service;
    private final MatchingService matching;
    private final AllocationService allocation;

    @GetMapping
    public List<AidRequest> list(@AuthenticationPrincipal Jwt jwt) {
        return CurrentUser.isCoordinator(jwt) ? service.list() : service.listFor(CurrentUser.id(jwt));
    }

    @PostMapping
    public AidRequest create(@Valid @RequestBody AidRequest body, @AuthenticationPrincipal Jwt jwt) {
        body.setRequesterId(CurrentUser.id(jwt)); // always the signed-in person, never what the browser claims
        return service.create(body);
    }

    @PostMapping("/{id}/status")
    public AidRequest changeStatus(@PathVariable Long id, @RequestParam RequestStatus to, @AuthenticationPrincipal Jwt jwt) {
        if (!CurrentUser.isCoordinator(jwt)) {
            // Everyone else may only cancel their own request.
            AidRequest r = service.get(id);
            if (to != RequestStatus.CANCELLED || !Objects.equals(r.getRequesterId(), CurrentUser.id(jwt))) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only a coordinator can do that. You can cancel your own requests.");
            }
        }
        return service.changeStatus(id, to);
    }

    /** Verified requests, most urgent / longest-waiting first. */
    @GetMapping("/queue")
    public List<AidRequest> queue() {
        return matching.priorityQueue();
    }

    /** Best donations for one request, highest score first. */
    @GetMapping("/{id}/matches")
    public List<MatchingService.Candidate> matches(@PathVariable Long id) {
        return matching.rank(id);
    }

    /** Reserve stock from a donation for this request and mark it MATCHED. */
    @PostMapping("/{id}/assign")
    public AidRequest assign(@PathVariable Long id, @RequestParam Long donationId) {
        return allocation.allocate(id, donationId);
    }

    @ExceptionHandler(IllegalStateException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    String conflict(IllegalStateException e) { return e.getMessage(); }

    @ExceptionHandler(NoSuchElementException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    String notFound(NoSuchElementException e) { return e.getMessage(); }
}
