package com.ecommerce.validation;

import java.util.Locale;
import java.util.regex.Pattern;

public final class CustomerValidator {
    private static final Pattern EMAIL = Pattern.compile("^[A-Z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Z0-9.-]+\\.[A-Z]{2,}$",
            Pattern.CASE_INSENSITIVE);
    private CustomerValidator() {}

    public record Registration(String name, String email, String password) {}

    public static String validateEmail(String email) {
        String e = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        if (e.length() > 150 || !EMAIL.matcher(e).matches()) throw new ValidationException("Enter a valid email address.");
        return e;
    }

    public static Registration validateRegistration(String name, String email, String password) {
        String n = name == null ? "" : name.trim().replaceAll("\\s+", " ");
        String e = validateEmail(email);
        if (n.length() < 2 || n.length() > 100 || n.chars().anyMatch(Character::isISOControl)) {
            throw new ValidationException("Name must be 2–100 characters.");
        }
        if (password == null || password.length() < 8 || password.length() > 72) {
            throw new ValidationException("Password must be between 8 and 72 characters.");
        }
        return new Registration(n, e, password);
    }
}
