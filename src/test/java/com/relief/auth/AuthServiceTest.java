package com.relief.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthServiceTest {
    private final List<AppUser> store = new ArrayList<>();
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private AuthService service;

    @BeforeEach
    void setUp() {
        AppUserRepository repo = mock(AppUserRepository.class);
        when(repo.save(any())).thenAnswer(inv -> {
            AppUser u = inv.getArgument(0);
            u.setId((long) store.size() + 1);
            store.add(u);
            return u;
        });
        when(repo.existsByEmailIgnoreCase(anyString())).thenAnswer(inv ->
                store.stream().anyMatch(u -> u.getEmail().equalsIgnoreCase(inv.getArgument(0))));
        when(repo.findByEmailIgnoreCase(anyString())).thenAnswer(inv ->
                store.stream().filter(u -> u.getEmail().equalsIgnoreCase(inv.getArgument(0))).findFirst());
        TokenService tokens = mock(TokenService.class);
        when(tokens.issue(any())).thenReturn("token");
        service = new AuthService(repo, encoder, tokens);
    }

    private RegisterRequest request(String email, Role role) {
        return new RegisterRequest("Aye Aye", email, "correct-horse", role, " 09 123 456 ");
    }

    @Test
    void registerStoresHashedPasswordAndLowercaseEmail() {
        AuthResponse r = service.register(request("Aye@Example.COM", Role.REQUESTER));
        assertEquals("aye@example.com", r.email());
        assertEquals(Role.REQUESTER, r.role());
        AppUser saved = store.get(0);
        assertNotEquals("correct-horse", saved.getPasswordHash());
        assertTrue(encoder.matches("correct-horse", saved.getPasswordHash()));
        assertEquals("09 123 456", saved.getPhone());
    }

    @Test
    void publicSignUpCannotCreateACoordinator() {
        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.register(request("boss@example.com", Role.COORDINATOR)));
        assertEquals(403, e.getStatusCode().value());
        assertTrue(store.isEmpty());
    }

    @Test
    void duplicateEmailIsRejectedEvenWithDifferentCase() {
        service.register(request("aye@example.com", Role.DONOR));
        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.register(request("AYE@example.com", Role.DONOR)));
        assertEquals(409, e.getStatusCode().value());
    }

    @Test
    void loginWorksWithCorrectPasswordOnly() {
        service.register(request("aye@example.com", Role.DONOR));
        AuthResponse ok = service.login(new LoginRequest("AYE@example.com", "correct-horse"));
        assertEquals("token", ok.token());

        ResponseStatusException wrong = assertThrows(ResponseStatusException.class,
                () -> service.login(new LoginRequest("aye@example.com", "wrong-password")));
        assertEquals(401, wrong.getStatusCode().value());

        ResponseStatusException unknown = assertThrows(ResponseStatusException.class,
                () -> service.login(new LoginRequest("nobody@example.com", "correct-horse")));
        assertEquals(401, unknown.getStatusCode().value());
    }
}
