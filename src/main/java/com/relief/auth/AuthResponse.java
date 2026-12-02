package com.relief.auth;

public record AuthResponse(String token, Long id, String name, String email, Role role) {
}
