package com.ecommerce.security;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/** Synchronizer-token CSRF defense for every unsafe HTTP method. */
@WebFilter("/*")
public class CsrfFilter implements Filter {
    public static final String SESSION_KEY = CsrfFilter.class.getName() + ".TOKEN";
    public static final String REQUEST_KEY = "csrfToken";
    private static final SecureRandom RANDOM = new SecureRandom();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;
        String method = req.getMethod();

        if (isSafe(method)) {
            HttpSession session = req.getSession(true);
            String token = (String) session.getAttribute(SESSION_KEY);
            if (token == null) {
                byte[] bytes = new byte[32];
                RANDOM.nextBytes(bytes);
                token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
                session.setAttribute(SESSION_KEY, token);
            }
            req.setAttribute(REQUEST_KEY, token);
            chain.doFilter(request, response);
            return;
        }

        HttpSession session = req.getSession(false);
        String expected = session == null ? null : (String) session.getAttribute(SESSION_KEY);
        String supplied = req.getParameter("_csrf");
        if (supplied == null || supplied.isBlank()) supplied = req.getHeader("X-CSRF-Token");

        if (expected == null || supplied == null ||
                !MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                                       supplied.getBytes(StandardCharsets.UTF_8))) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN, "CSRF token missing or invalid. Refresh the page and try again.");
            return;
        }
        req.setAttribute(REQUEST_KEY, expected);
        chain.doFilter(request, response);
    }

    private boolean isSafe(String method) {
        return "GET".equals(method) || "HEAD".equals(method) ||
               "OPTIONS".equals(method) || "TRACE".equals(method);
    }
}
