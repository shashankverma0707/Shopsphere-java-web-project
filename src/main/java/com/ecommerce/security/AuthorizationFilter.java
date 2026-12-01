package com.ecommerce.security;

import com.ecommerce.model.User;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.*;

import java.io.IOException;

/** Enforces customer/admin access at the URL boundary, not only inside JSPs. */
@WebFilter(urlPatterns = {"/checkout", "/orders", "/admin/*"})
public class AuthorizationFilter implements Filter {
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;
        User user = (User) (req.getSession(false) == null ? null :
                req.getSession(false).getAttribute("user"));

        if (!AuthorizationPolicy.isAuthenticated(user)) {
            res.sendRedirect(req.getContextPath() + "/login");
            return;
        }
        if (req.getRequestURI().contains("/admin/") && !AuthorizationPolicy.canManageInventory(user)) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN, "Administrator access required.");
            return;
        }
        chain.doFilter(request, response);
    }
}
