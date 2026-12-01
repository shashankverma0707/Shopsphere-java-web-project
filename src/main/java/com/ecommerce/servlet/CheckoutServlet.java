package com.ecommerce.servlet;

import com.ecommerce.exception.AppException;
import com.ecommerce.model.CartItem;
import com.ecommerce.model.User;
import com.ecommerce.service.OrderProcessingService;
import com.ecommerce.service.OrderService;
import com.ecommerce.service.OrderWorkerListener;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

@WebServlet("/checkout")
public class CheckoutServlet extends HttpServlet {
    private final OrderService service = new OrderService();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = (User) req.getSession(false).getAttribute("user");
        @SuppressWarnings("unchecked")
        Map<Integer, CartItem> cart = (Map<Integer, CartItem>) req.getSession().getAttribute("cart");
        if (cart == null) cart = new LinkedHashMap<>();

        try {
            String paymentMethod = req.getParameter("paymentMethod");
            int orderId = service.checkout(user.getId(), cart, paymentMethod == null ? "COD" : paymentMethod);
            req.getSession().removeAttribute("cart");

            OrderProcessingService processor = OrderWorkerListener.from(getServletContext());
            if (processor != null) processor.processAsync(orderId);

            req.setAttribute("orderId", orderId);
            req.setAttribute("message", "Your order is placed. Cash on Delivery is selected; payment remains pending until delivery.");
            req.getRequestDispatcher("/WEB-INF/views/success.jsp").forward(req, resp);
        } catch (AppException | IllegalArgumentException e) {
            req.setAttribute("error", e.getMessage());
            req.getRequestDispatcher("/WEB-INF/views/cart.jsp").forward(req, resp);
        } catch (Exception e) {
            throw new ServletException("Unable to place order.", e);
        }
    }
}
