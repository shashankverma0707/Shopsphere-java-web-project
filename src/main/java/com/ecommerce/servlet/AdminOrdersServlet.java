package com.ecommerce.servlet;

import com.ecommerce.dao.OrderDAO;
import com.ecommerce.model.OrderStatus;
import com.ecommerce.model.User;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;

@WebServlet("/admin/orders")
public class AdminOrdersServlet extends HttpServlet {
    private final OrderDAO dao = new OrderDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = (User) (req.getSession(false) == null ? null : req.getSession(false).getAttribute("user"));
        if (user == null || !"ADMIN".equals(user.getRole())) { resp.sendError(403); return; }
        try {
            req.setAttribute("orders", dao.findAllForAdmin());
            req.getRequestDispatcher("/WEB-INF/views/admin-orders.jsp").forward(req, resp);
        } catch (Exception e) { throw new ServletException("Unable to load orders.", e); }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = (User) (req.getSession(false) == null ? null : req.getSession(false).getAttribute("user"));
        if (user == null || !"ADMIN".equals(user.getRole())) { resp.sendError(403); return; }
        try {
            int id = Integer.parseInt(req.getParameter("id"));
            OrderStatus target = OrderStatus.valueOf(req.getParameter("status"));
            dao.transitionStatus(id, target, user.getEmail(), "Status updated by administrator.");
            resp.sendRedirect(req.getContextPath() + "/admin/orders");
        } catch (IllegalArgumentException e) {
            req.setAttribute("error", "Invalid order status or order ID.");
            doGet(req, resp);
        } catch (IllegalStateException e) {
            req.setAttribute("error", e.getMessage());
            doGet(req, resp);
        } catch (Exception e) { throw new ServletException("Unable to update order.", e); }
    }
}
