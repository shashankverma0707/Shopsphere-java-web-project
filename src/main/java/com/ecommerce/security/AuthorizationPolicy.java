package com.ecommerce.security;

import com.ecommerce.model.User;

public final class AuthorizationPolicy {
    private AuthorizationPolicy() {}

    public static boolean isAuthenticated(User user) {
        return user != null;
    }

    public static boolean canManageInventory(User user) {
        return user != null && "ADMIN".equals(user.getRole());
    }
}
