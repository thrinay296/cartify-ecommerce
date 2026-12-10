package com.cartify.security;

import org.springframework.security.core.Authentication;

public final class Authorities {
    private Authorities() {}

    public static boolean admin(Authentication authentication) {
        return authentication.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }
}
