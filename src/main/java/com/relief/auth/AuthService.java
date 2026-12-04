package com.relief.auth;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final AppUserRepository users;
    private final PasswordEncoder encoder;
    private final TokenService tokens;

    /** Off while building and testing. Switch on with app.require-phone=true when the project is finished. */
    @Value("${app.require-phone:false}")
    private boolean requirePhone;

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        if (req.role() == Role.COORDINATOR) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Coordinator accounts are created by an administrator.");
        }
        if (requirePhone && (req.phone() == null || req.phone().isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Please add a phone number so a coordinator can reach you.");
        }
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "An account with this email already exists. Try signing in.");
        }
        AppUser u = new AppUser();
        u.setName(req.name().trim());
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(req.password()));
        u.setRole(req.role());
        u.setPhone(req.phone() == null || req.phone().isBlank() ? null : req.phone().trim());
        AppUser saved = users.save(u);
        return response(saved);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        AppUser u = users.findByEmailIgnoreCase(req.email().trim()).orElse(null);
        if (u == null || !encoder.matches(req.password(), u.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email or password is not correct.");
        }
        return response(u);
    }

    private AuthResponse response(AppUser u) {
        return new AuthResponse(tokens.issue(u), u.getId(), u.getName(), u.getEmail(), u.getRole());
    }
}
