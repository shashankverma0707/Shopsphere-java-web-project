package com.ecommerce.dao;

import com.ecommerce.model.CartItem;
import com.ecommerce.model.Product;
import com.ecommerce.model.User;
import com.ecommerce.security.AuthorizationPolicy;
import org.junit.jupiter.api.*;

import java.math.BigDecimal;
import java.sql.*;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * JDBC integration tests. Set ECOM_TEST_DB_URL/USER/PASSWORD to a disposable MySQL schema
 * created with database/schema.sql. Tests are skipped when the URL is not configured.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class OrderDAOIntegrationTest {
    private String url, user, password;
    private int userId, productId;

    @BeforeAll void connectIfConfigured() {
        url = System.getenv("ECOM_TEST_DB_URL");
        Assumptions.assumeTrue(url != null && !url.isBlank(),
                "Set ECOM_TEST_DB_URL to run MySQL integration tests.");
        user = System.getenv().getOrDefault("ECOM_TEST_DB_USER", "root");
        password = System.getenv().getOrDefault("ECOM_TEST_DB_PASSWORD", "");
        DbConnection.configureForTests(url, user, password);
    }

    @BeforeEach void seed() throws Exception {
        try (Connection c = DbConnection.get(); Statement s = c.createStatement()) {
            s.executeUpdate("DELETE FROM order_events");
            s.executeUpdate("DELETE FROM payments");
            s.executeUpdate("DELETE FROM order_items");
            s.executeUpdate("DELETE FROM orders");
            s.executeUpdate("DELETE FROM products");
            s.executeUpdate("DELETE FROM users");
            try (PreparedStatement p = c.prepareStatement(
                    "INSERT INTO users(name,email,password_hash,role) VALUES('Test Buyer','buyer@test.local','not-used','CUSTOMER')",
                    Statement.RETURN_GENERATED_KEYS)) {
                p.executeUpdate(); try (ResultSet r = p.getGeneratedKeys()) { r.next(); userId = r.getInt(1); }
            }
            try (PreparedStatement p = c.prepareStatement(
                    "INSERT INTO products(name,description,price,stock,category) VALUES('Test Item','integration item',10.00,1,'Test')",
                    Statement.RETURN_GENERATED_KEYS)) {
                p.executeUpdate(); try (ResultSet r = p.getGeneratedKeys()) { r.next(); productId = r.getInt(1); }
            }
        }
    }

    @AfterAll void closePool() { DbConnection.shutdown(); }

    @Test void checkoutUsesDatabasePriceAndReducesStock() throws Exception {
        int orderId = new OrderDAO().createOrder(userId, cart(1));
        try (Connection c = DbConnection.get();
             PreparedStatement p = c.prepareStatement("SELECT total_amount,status FROM orders WHERE id=?")) {
            p.setInt(1, orderId);
            try (ResultSet r = p.executeQuery()) {
                assertTrue(r.next());
                assertEquals(new BigDecimal("10.00"), r.getBigDecimal("total_amount"));
                assertEquals("PLACED", r.getString("status"));
            }
        }
        try (Connection c = DbConnection.get();
             PreparedStatement p = c.prepareStatement("SELECT stock FROM products WHERE id=?")) {
            p.setInt(1, productId);
            try (ResultSet r = p.executeQuery()) { r.next(); assertEquals(0, r.getInt(1)); }
        }
    }

    @Test void simultaneousCheckoutsCannotOversellSingleUnit() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        Callable<Boolean> attempt = () -> {
            start.await();
            try { new OrderDAO().createOrder(userId, cart(1)); return true; }
            catch (SQLException expectedConflict) { return false; }
        };
        try {
            Future<Boolean> first = pool.submit(attempt);
            Future<Boolean> second = pool.submit(attempt);
            start.countDown();
            int accepted = (first.get(10, TimeUnit.SECONDS) ? 1 : 0) +
                           (second.get(10, TimeUnit.SECONDS) ? 1 : 0);
            assertEquals(1, accepted);
        } finally { pool.shutdownNow(); }
    }


    @Test void databaseRoleControlsAdminAuthorization() throws Exception {
        UserDAO users = new UserDAO();
        User customer = users.findByEmail("buyer@test.local");
        assertNotNull(customer);
        assertFalse(AuthorizationPolicy.canManageInventory(customer));

        try (Connection c = DbConnection.get();
             PreparedStatement p = c.prepareStatement("UPDATE users SET role='ADMIN' WHERE id=?")) {
            p.setInt(1, userId);
            assertEquals(1, p.executeUpdate());
        }

        User admin = users.findByEmail("buyer@test.local");
        assertNotNull(admin);
        assertTrue(AuthorizationPolicy.canManageInventory(admin));
    }

    private Map<Integer, CartItem> cart(int quantity) {
        Map<Integer, CartItem> items = new LinkedHashMap<>();
        Product p = new Product(productId, "Stale client value", "", new BigDecimal("0.01"), 99, "Test", "");
        items.put(productId, new CartItem(p, quantity));
        return items;
    }
}
