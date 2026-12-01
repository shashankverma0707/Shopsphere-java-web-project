package com.ecommerce.dao;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Central HikariCP connection pool.
 * Connections returned by get() must be closed by callers; HikariCP returns them to the pool.
 */
public final class DbConnection {
    private static volatile HikariDataSource dataSource;

    private DbConnection() {}

    public static Connection get() throws SQLException {
        return pool().getConnection();
    }

    private static HikariDataSource pool() {
        HikariDataSource current = dataSource;
        if (current == null) {
            synchronized (DbConnection.class) {
                current = dataSource;
                if (current == null) {
                    dataSource = current = create(
                        env("ECOM_DB_URL", "jdbc:mysql://localhost:3306/ecommerce_db?useSSL=false&serverTimezone=UTC"),
                        env("ECOM_DB_USER", "root"),
                        env("ECOM_DB_PASSWORD", ""),
                        integerEnv("ECOM_DB_POOL_SIZE", 10)
                    );
                }
            }
        }
        return current;
    }

    private static HikariDataSource create(String url, String user, String password, int maxPoolSize) {
        HikariConfig config = new HikariConfig();
        config.setPoolName("ShopSphere-Hikari");
        config.setJdbcUrl(url);
        config.setUsername(user);
        config.setPassword(password);
        config.setMaximumPoolSize(Math.max(2, Math.min(maxPoolSize, 30)));
        config.setMinimumIdle(1);
        config.setConnectionTimeout(10_000);
        config.setValidationTimeout(5_000);
        config.setIdleTimeout(300_000);
        config.setMaxLifetime(1_500_000);
        config.setAutoCommit(true);
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        return new HikariDataSource(config);
    }

    /** Used by integration tests to point the pool at a disposable test schema. */
    static synchronized void configureForTests(String url, String user, String password) {
        shutdown();
        dataSource = create(url, user, password, 4);
    }

    public static synchronized void shutdown() {
        if (dataSource != null) {
            dataSource.close();
            dataSource = null;
        }
    }

    private static String env(String key, String fallback) {
        String value = System.getenv(key);
        return value == null || value.isBlank() ? fallback : value;
    }

    private static int integerEnv(String key, int fallback) {
        try { return Integer.parseInt(env(key, Integer.toString(fallback))); }
        catch (NumberFormatException ignored) { return fallback; }
    }
}
