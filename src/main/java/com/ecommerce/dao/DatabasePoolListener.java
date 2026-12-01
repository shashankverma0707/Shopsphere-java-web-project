package com.ecommerce.dao;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.SessionCookieConfig;
import jakarta.servlet.annotation.WebListener;

/** Closes the application pool and configures session-cookie security at startup. */
@WebListener
public class DatabasePoolListener implements ServletContextListener {
    @Override
    public void contextInitialized(ServletContextEvent event) {
        SessionCookieConfig cookie = event.getServletContext().getSessionCookieConfig();
        cookie.setHttpOnly(true);
        cookie.setSecure(Boolean.parseBoolean(System.getenv().getOrDefault("SHOPSPHERE_COOKIE_SECURE", "false")));
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        DbConnection.shutdown();
    }
}
