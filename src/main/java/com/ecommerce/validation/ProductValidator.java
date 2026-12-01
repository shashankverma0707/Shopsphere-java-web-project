package com.ecommerce.validation;

import com.ecommerce.model.Product;

import java.math.BigDecimal;
import java.net.URI;
import java.util.Locale;

public final class ProductValidator {
    private static final BigDecimal MAX_PRICE = new BigDecimal("99999999.99");
    private ProductValidator() {}

    public static Product validate(Product p) {
        if (p == null) throw new ValidationException("Product details are required.");
        String name = clean(p.getName());
        String description = p.getDescription() == null ? "" : p.getDescription().trim();
        String category = clean(p.getCategory());
        String imageUrl = p.getImageUrl() == null ? "" : p.getImageUrl().trim();

        if (name.length() < 2 || name.length() > 150) throw new ValidationException("Product name must be 2–150 characters.");
        if (description.length() > 500) throw new ValidationException("Description cannot exceed 500 characters.");
        if (category.length() < 2 || category.length() > 80) throw new ValidationException("Category must be 2–80 characters.");
        if (p.getPrice() == null || p.getPrice().compareTo(BigDecimal.ZERO) <= 0 ||
                p.getPrice().compareTo(MAX_PRICE) > 0 || p.getPrice().scale() > 2) {
            throw new ValidationException("Price must be between 0.01 and 99,999,999.99 with at most 2 decimals.");
        }
        if (p.getStock() < 0 || p.getStock() > 1_000_000) throw new ValidationException("Inventory quantity must be between 0 and 1,000,000.");
        if (imageUrl.length() > 500) throw new ValidationException("Image URL cannot exceed 500 characters.");
        if (!imageUrl.isEmpty()) {
            try {
                URI uri = URI.create(imageUrl);
                String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
                if (!uri.isAbsolute() || !(scheme.equals("https")) || uri.getHost() == null) {
                    throw new ValidationException("Image URL must be an absolute HTTPS URL.");
                }
            } catch (IllegalArgumentException ex) {
                if (ex instanceof ValidationException ve) throw ve;
                throw new ValidationException("Image URL is invalid.");
            }
        }
        p.setName(name); p.setDescription(description); p.setCategory(category); p.setImageUrl(imageUrl);
        return p;
    }

    private static String clean(String s) { return s == null ? "" : s.trim(); }
}
