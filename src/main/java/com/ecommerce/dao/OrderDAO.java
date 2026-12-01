package com.ecommerce.dao;

import com.ecommerce.model.*;
import com.ecommerce.service.OrderStateMachine;

import java.math.BigDecimal;
import java.sql.*;
import java.util.*;

/** JDBC order repository. Totals and prices are always re-read from the locked database rows. */
public class OrderDAO {
    public int createOrder(int userId, Map<Integer, CartItem> cart) throws SQLException {
        return createOrder(userId, cart, "COD");
    }

    public int createOrder(int userId, Map<Integer, CartItem> cart, String paymentMethod) throws SQLException {
        if (userId <= 0) throw new IllegalArgumentException("A signed-in customer is required.");
        if (cart == null || cart.isEmpty()) throw new IllegalArgumentException("Cart is empty.");
        if (!"COD".equals(paymentMethod)) throw new IllegalArgumentException("Online payment is not configured. Select Cash on Delivery.");

        try (Connection c = DbConnection.get()) {
            c.setAutoCommit(false);
            try {
                List<Integer> ids = new ArrayList<>(cart.keySet());
                Collections.sort(ids); // stable lock order reduces deadlock probability
                Map<Integer, LockedProduct> locked = new LinkedHashMap<>();
                BigDecimal total = BigDecimal.ZERO;

                for (Integer id : ids) {
                    CartItem item = cart.get(id);
                    if (id == null || item == null || item.getQuantity() < 1 || item.getQuantity() > 99) {
                        throw new IllegalArgumentException("Cart contains an invalid item or quantity.");
                    }
                    try (PreparedStatement p = c.prepareStatement(
                            "SELECT id,name,price,stock FROM products WHERE id=? AND active=TRUE FOR UPDATE")) {
                        p.setInt(1, id);
                        try (ResultSet rs = p.executeQuery()) {
                            if (!rs.next()) throw new SQLException("A product is no longer available.");
                            int stock = rs.getInt("stock");
                            if (stock < item.getQuantity()) {
                                throw new SQLException("Insufficient stock for " + rs.getString("name") +
                                        ". Available: " + stock + ", requested: " + item.getQuantity());
                            }
                            LockedProduct product = new LockedProduct(rs.getString("name"), rs.getBigDecimal("price"), stock);
                            locked.put(id, product);
                            total = total.add(product.price().multiply(BigDecimal.valueOf(item.getQuantity())));
                        }
                    }
                }

                int orderId;
                try (PreparedStatement p = c.prepareStatement(
                        "INSERT INTO orders(user_id,total_amount,status,payment_method,payment_status) VALUES(?,?,'PLACED','COD','PENDING')",
                        Statement.RETURN_GENERATED_KEYS)) {
                    p.setInt(1, userId); p.setBigDecimal(2, total); p.executeUpdate();
                    try (ResultSet keys = p.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("Could not obtain generated order ID.");
                        orderId = keys.getInt(1);
                    }
                }

                for (Integer id : ids) {
                    CartItem item = cart.get(id);
                    LockedProduct product = locked.get(id);
                    try (PreparedStatement p = c.prepareStatement(
                            "INSERT INTO order_items(order_id,product_id,quantity,unit_price) VALUES(?,?,?,?)")) {
                        p.setInt(1, orderId); p.setInt(2, id); p.setInt(3, item.getQuantity());
                        p.setBigDecimal(4, product.price()); p.executeUpdate();
                    }
                    try (PreparedStatement p = c.prepareStatement(
                            "UPDATE products SET stock=stock-? WHERE id=? AND stock>=?")) {
                        p.setInt(1, item.getQuantity()); p.setInt(2, id); p.setInt(3, item.getQuantity());
                        if (p.executeUpdate() != 1) throw new SQLException("Inventory changed during checkout. Please retry.");
                    }
                }

                try (PreparedStatement p = c.prepareStatement(
                        "INSERT INTO payments(order_id,method,status,amount) VALUES(?,'COD','PENDING',?)")) {
                    p.setInt(1, orderId); p.setBigDecimal(2, total); p.executeUpdate();
                }
                addEvent(c, orderId, "PLACED", "Order placed; payment due on delivery.", "CUSTOMER");
                c.commit();
                return orderId;
            } catch (Exception ex) {
                try { c.rollback(); } catch (SQLException rollback) { ex.addSuppressed(rollback); }
                if (ex instanceof SQLException se) throw se;
                if (ex instanceof RuntimeException re) throw re;
                throw new SQLException("Order transaction failed.", ex);
            } finally {
                try { c.setAutoCommit(true); } catch (SQLException ignored) { }
            }
        }
    }

    /** Worker moves newly committed orders to PROCESSING and records the transition. */
    public boolean markProcessing(int orderId) throws SQLException {
        return transitionStatus(orderId, OrderStatus.PROCESSING, "SYSTEM", "Queued order passed post-checkout validation.");
    }

    public boolean transitionStatus(int orderId, OrderStatus target, String actor, String note) throws SQLException {
        try (Connection c = DbConnection.get()) {
            c.setAutoCommit(false);
            try {
                OrderStatus current;
                String paymentMethod;
                try (PreparedStatement p = c.prepareStatement(
                        "SELECT status,payment_method FROM orders WHERE id=? FOR UPDATE")) {
                    p.setInt(1, orderId);
                    try (ResultSet rs = p.executeQuery()) {
                        if (!rs.next()) throw new SQLException("Order not found.");
                        current = OrderStatus.valueOf(rs.getString("status"));
                        paymentMethod = rs.getString("payment_method");
                    }
                }
                OrderStateMachine.requireTransition(current, target);
                try (PreparedStatement p = c.prepareStatement("UPDATE orders SET status=? WHERE id=? AND status=?")) {
                    p.setString(1, target.name()); p.setInt(2, orderId); p.setString(3, current.name());
                    if (p.executeUpdate() != 1) throw new SQLException("Order status changed concurrently. Refresh and retry.");
                }
                if (target == OrderStatus.CANCELLED &&
                        (current == OrderStatus.PLACED || current == OrderStatus.PROCESSING)) {
                    try (PreparedStatement items = c.prepareStatement(
                            "SELECT product_id,quantity FROM order_items WHERE order_id=?")) {
                        items.setInt(1, orderId);
                        try (ResultSet rs = items.executeQuery()) {
                            while (rs.next()) {
                                try (PreparedStatement restore = c.prepareStatement(
                                        "UPDATE products SET stock=stock+? WHERE id=?")) {
                                    restore.setInt(1, rs.getInt("quantity"));
                                    restore.setInt(2, rs.getInt("product_id"));
                                    restore.executeUpdate();
                                }
                            }
                        }
                    }
                }
                if (target == OrderStatus.DELIVERED && "COD".equals(paymentMethod)) {
                    try (PreparedStatement p = c.prepareStatement("UPDATE payments SET status='PAID',paid_at=CURRENT_TIMESTAMP WHERE order_id=? AND status='PENDING'")) {
                        p.setInt(1, orderId); p.executeUpdate();
                    }
                    try (PreparedStatement p = c.prepareStatement("UPDATE orders SET payment_status='PAID' WHERE id=?")) {
                        p.setInt(1, orderId); p.executeUpdate();
                    }
                } else if (target == OrderStatus.CANCELLED) {
                    try (PreparedStatement p = c.prepareStatement("UPDATE payments SET status='VOID' WHERE order_id=? AND status='PENDING'")) {
                        p.setInt(1, orderId); p.executeUpdate();
                    }
                    try (PreparedStatement p = c.prepareStatement("UPDATE orders SET payment_status='VOID' WHERE id=? AND payment_status='PENDING'")) {
                        p.setInt(1, orderId); p.executeUpdate();
                    }
                }
                addEvent(c, orderId, target.name(), note == null ? "" : note, actor == null ? "SYSTEM" : actor);
                c.commit();
                return true;
            } catch (Exception ex) {
                try { c.rollback(); } catch (SQLException rollback) { ex.addSuppressed(rollback); }
                if (ex instanceof SQLException se) throw se;
                if (ex instanceof RuntimeException re) throw re;
                throw new SQLException("Order transition failed.", ex);
            } finally {
                try { c.setAutoCommit(true); } catch (SQLException ignored) { }
            }
        }
    }

    public List<AdminOrderSummary> findAllForAdmin() throws SQLException {
        List<AdminOrderSummary> out = new ArrayList<>();
        String sql = "SELECT o.id,u.email,o.total_amount,o.status,o.payment_method,o.payment_status,o.created_at " +
                     "FROM orders o JOIN users u ON u.id=o.user_id ORDER BY o.created_at DESC LIMIT 250";
        try (Connection c = DbConnection.get(); PreparedStatement p = c.prepareStatement(sql);
             ResultSet rs = p.executeQuery()) {
            while (rs.next()) out.add(new AdminOrderSummary(rs.getInt("id"), rs.getString("email"),
                    rs.getBigDecimal("total_amount"), rs.getString("status"), rs.getString("payment_method"),
                    rs.getString("payment_status"), rs.getTimestamp("created_at").toLocalDateTime()));
        }
        return out;
    }

    private void addEvent(Connection c, int orderId, String event, String detail, String actor) throws SQLException {
        try (PreparedStatement p = c.prepareStatement(
                "INSERT INTO order_events(order_id,event_type,detail,actor) VALUES(?,?,?,?)")) {
            p.setInt(1, orderId); p.setString(2, event); p.setString(3, detail); p.setString(4, actor); p.executeUpdate();
        }
    }

    private record LockedProduct(String name, BigDecimal price, int stock) {}
}
