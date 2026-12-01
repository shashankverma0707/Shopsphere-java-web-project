package com.ecommerce.service;

import com.ecommerce.dao.OrderDAO;
import com.ecommerce.exception.AppException;
import com.ecommerce.model.CartItem;

import java.sql.SQLException;
import java.util.Map;

public class OrderService {
    private final OrderDAO dao = new OrderDAO();

    public int checkout(int userId, Map<Integer, CartItem> cart) throws AppException {
        return checkout(userId, cart, "COD");
    }

    public int checkout(int userId, Map<Integer, CartItem> cart, String paymentMethod) throws AppException {
        try {
            if (paymentMethod == null || !paymentMethod.equals("COD")) {
                throw new IllegalArgumentException("Online payment is not configured yet. Please choose Cash on Delivery.");
            }
            return dao.createOrder(userId, cart, paymentMethod);
        } catch (SQLException | RuntimeException e) {
            throw new AppException("Checkout failed: " + e.getMessage(), e);
        }
    }
}
