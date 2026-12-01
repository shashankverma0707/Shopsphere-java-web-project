package com.ecommerce.service;

import com.ecommerce.model.OrderStatus;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OrderStateMachineTest {
    @Test void acceptsNormalFulfilmentFlow() {
        assertTrue(OrderStateMachine.canTransition(OrderStatus.PLACED, OrderStatus.PROCESSING));
        assertTrue(OrderStateMachine.canTransition(OrderStatus.PROCESSING, OrderStatus.SHIPPED));
        assertTrue(OrderStateMachine.canTransition(OrderStatus.SHIPPED, OrderStatus.DELIVERED));
    }
    @Test void rejectsSkippingAndTerminalStateChanges() {
        assertFalse(OrderStateMachine.canTransition(OrderStatus.PLACED, OrderStatus.DELIVERED));
        assertFalse(OrderStateMachine.canTransition(OrderStatus.DELIVERED, OrderStatus.CANCELLED));
    }
}
