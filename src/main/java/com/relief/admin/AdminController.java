package com.relief.admin;

import com.relief.auth.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

/** Everything under /api/admin is for coordinators only (see SecurityConfig). */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {
    private final AdminService service;

    public record NoteBody(@NotNull ContactNote.Outcome outcome, @Size(max = 500) String note) {
    }

    @GetMapping("/requests/{id}")
    public AdminDetail request(@PathVariable Long id) {
        return service.requestDetail(id);
    }

    @GetMapping("/donations/{id}")
    public AdminDetail donation(@PathVariable Long id) {
        return service.donationDetail(id);
    }

    @PostMapping("/requests/{id}/notes")
    public ContactNote requestNote(@PathVariable Long id, @Valid @RequestBody NoteBody body,
                                   @AuthenticationPrincipal Jwt jwt) {
        return service.addNote(AdminService.REQUEST, id, body.outcome(), body.note(), CurrentUser.id(jwt));
    }

    @PostMapping("/donations/{id}/notes")
    public ContactNote donationNote(@PathVariable Long id, @Valid @RequestBody NoteBody body,
                                    @AuthenticationPrincipal Jwt jwt) {
        return service.addNote(AdminService.DONATION, id, body.outcome(), body.note(), CurrentUser.id(jwt));
    }
}
