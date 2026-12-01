package com.ecommerce.validation;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CustomerValidatorTest {
    @Test void normalizesNameAndEmail() {
        var v = CustomerValidator.validateRegistration("  Sam   User ", "SAM@example.com", "Password123");
        assertEquals("Sam User", v.name());
        assertEquals("sam@example.com", v.email());
    }

    @Test void rejectsInvalidEmail() {
        assertThrows(ValidationException.class,
                () -> CustomerValidator.validateRegistration("Sam", "not-an-email", "Password123"));
    }

    @Test void rejectsLongPasswordBeyondBcryptLimit() {
        assertThrows(ValidationException.class,
                () -> CustomerValidator.validateRegistration("Sam", "sam@example.com", "x".repeat(73)));
    }
}
