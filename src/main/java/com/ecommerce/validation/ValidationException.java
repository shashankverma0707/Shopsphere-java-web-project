package com.ecommerce.validation;

public class ValidationException extends IllegalArgumentException {
    public ValidationException(String message) { super(message); }
}
