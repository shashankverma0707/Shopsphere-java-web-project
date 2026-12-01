package com.ecommerce.security;

import com.ecommerce.model.Admin;
import com.ecommerce.model.Customer;
import com.ecommerce.model.User;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AuthorizationPolicyTest {
    @Test void guestCannotAccessAdmin() { assertFalse(AuthorizationPolicy.canManageInventory(null)); }
    @Test void customerCannotManageInventory() {
        User customer = new Customer(1, "Customer", "customer@example.com", "hash");
        assertFalse(AuthorizationPolicy.canManageInventory(customer));
        assertTrue(AuthorizationPolicy.isAuthenticated(customer));
    }
    @Test void adminCanManageInventory() {
        User admin = new Admin(2, "Admin", "admin@example.com", "hash");
        assertTrue(AuthorizationPolicy.canManageInventory(admin));
    }
}
