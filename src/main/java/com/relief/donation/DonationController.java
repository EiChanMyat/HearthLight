package com.relief.donation;

import com.relief.auth.CurrentUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/donations")
@RequiredArgsConstructor
public class DonationController {
    private final DonationService service;

    @GetMapping
    public List<Donation> list(@AuthenticationPrincipal Jwt jwt) {
        return CurrentUser.isCoordinator(jwt) ? service.list() : service.listFor(CurrentUser.id(jwt));
    }

    @PostMapping
    public Donation create(@Valid @RequestBody Donation body, @AuthenticationPrincipal Jwt jwt) {
        body.setDonorId(CurrentUser.id(jwt)); // always the signed-in person, never what the browser claims
        return service.create(body);
    }
}
