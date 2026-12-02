package com.relief.auth;

import org.springframework.security.oauth2.jwt.Jwt;

/** Reads who is calling from the verified login token. */
public final class CurrentUser {
    private CurrentUser() {
    }

    public static Long id(Jwt jwt) {
        Number n = jwt.getClaim("uid");
        return n.longValue();
    }

    public static boolean isCoordinator(Jwt jwt) {
        return Role.COORDINATOR.name().equals(jwt.getClaimAsString("role"));
    }
}
