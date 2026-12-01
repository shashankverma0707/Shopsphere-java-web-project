package com.ecommerce.service;

import com.ecommerce.model.OrderStatus;

public final class OrderStateMachine {
    private OrderStateMachine() {}

    public static boolean canTransition(OrderStatus from, OrderStatus to) {
        if (from == null || to == null || from == to) return false;
        return switch (from) {
            case PLACED -> to == OrderStatus.PROCESSING || to == OrderStatus.CANCELLED;
            case PROCESSING -> to == OrderStatus.SHIPPED || to == OrderStatus.CANCELLED;
            case SHIPPED -> to == OrderStatus.DELIVERED;
            case DELIVERED, CANCELLED -> false;
        };
    }

    public static void requireTransition(OrderStatus from, OrderStatus to) {
        if (!canTransition(from, to)) {
            throw new IllegalStateException("Invalid order transition: " + from + " -> " + to);
        }
    }
}
