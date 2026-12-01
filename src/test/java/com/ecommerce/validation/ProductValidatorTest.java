package com.ecommerce.validation;

import com.ecommerce.model.Product;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class ProductValidatorTest {
    @Test void acceptsValidProductAndNormalizesText() {
        Product p = new Product(0, "  Mouse  ", " wireless ", new BigDecimal("499.00"), 12, " Accessories ", "");
        ProductValidator.validate(p);
        assertEquals("Mouse", p.getName());
        assertEquals("Accessories", p.getCategory());
    }

    @Test void rejectsNegativePrice() {
        Product p = new Product(0, "Mouse", "", new BigDecimal("-1.00"), 1, "Devices", "");
        assertThrows(ValidationException.class, () -> ProductValidator.validate(p));
    }

    @Test void rejectsNegativeStock() {
        Product p = new Product(0, "Mouse", "", new BigDecimal("1.00"), -1, "Devices", "");
        assertThrows(ValidationException.class, () -> ProductValidator.validate(p));
    }

    @Test void rejectsJavascriptImageUrl() {
        Product p = new Product(0, "Mouse", "", new BigDecimal("1.00"), 1, "Devices", "javascript:alert(1)");
        assertThrows(ValidationException.class, () -> ProductValidator.validate(p));
    }
}
