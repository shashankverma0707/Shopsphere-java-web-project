package com.ecommerce.servlet;

import com.ecommerce.model.Product;
import com.ecommerce.model.User;
import com.ecommerce.service.ProductService;
import com.ecommerce.validation.ProductValidator;
import com.ecommerce.validation.ValidationException;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.math.BigDecimal;

@WebServlet("/admin/products")
public class AdminProductServlet extends HttpServlet {
    private final ProductService service = new ProductService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = (User) (req.getSession(false) == null ? null : req.getSession(false).getAttribute("user"));
        if (user == null || !"ADMIN".equals(user.getRole())) { resp.sendError(403); return; }
        try {
            String edit = req.getParameter("edit");
            if (edit != null && !edit.isBlank()) {
                Product product = service.get(parsePositiveId(edit));
                if (product == null) { resp.sendError(404); return; }
                req.setAttribute("editingProduct", product);
            }
            req.setAttribute("products", service.list(null));
            req.getRequestDispatcher("/WEB-INF/views/admin-products.jsp").forward(req, resp);
        } catch (ValidationException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("products", service.list(null));
            req.getRequestDispatcher("/WEB-INF/views/admin-products.jsp").forward(req, resp);
        } catch (Exception e) {
            throw new ServletException("Unable to load inventory.", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = (User) (req.getSession(false) == null ? null : req.getSession(false).getAttribute("user"));
        if (user == null || !"ADMIN".equals(user.getRole())) { resp.sendError(403); return; }
        req.setCharacterEncoding("UTF-8");
        try {
            String action = value(req.getParameter("action"));
            if ("delete".equals(action)) {
                service.delete(parsePositiveId(req.getParameter("id")));
            } else {
                Product p = new Product(
                        "update".equals(action) ? parsePositiveId(req.getParameter("id")) : 0,
                        req.getParameter("name"),
                        req.getParameter("description"),
                        new BigDecimal(required(req, "price")),
                        Integer.parseInt(required(req, "stock")),
                        req.getParameter("category"),
                        req.getParameter("imageUrl")
                );
                ProductValidator.validate(p);
                if ("update".equals(action)) {
                    if (!service.update(p)) throw new ValidationException("Product was not found or no longer exists.");
                } else if ("create".equals(action) || action.isEmpty()) {
                    service.add(p);
                } else {
                    throw new ValidationException("Unsupported inventory action.");
                }
            }
            resp.sendRedirect(req.getContextPath() + "/admin/products");
        } catch (NumberFormatException e) {
            showError(req, resp, "Product ID, price and stock must be valid numbers.");
        } catch (IllegalArgumentException e) {
            showError(req, resp, e.getMessage());
        } catch (Exception e) {
            throw new ServletException("Inventory update failed.", e);
        }
    }

    private void showError(HttpServletRequest req, HttpServletResponse resp, String message) throws ServletException, IOException {
        req.setAttribute("error", message);
        try { req.setAttribute("products", service.list(null)); }
        catch (Exception e) { throw new ServletException(e); }
        req.getRequestDispatcher("/WEB-INF/views/admin-products.jsp").forward(req, resp);
    }

    private String required(HttpServletRequest req, String key) {
        String value = req.getParameter(key);
        if (value == null || value.isBlank()) throw new ValidationException("Field is required: " + key);
        return value.trim();
    }
    private String value(String v) { return v == null ? "" : v.trim(); }
    private int parsePositiveId(String value) {
        int id = Integer.parseInt(value);
        if (id <= 0) throw new ValidationException("Invalid product ID.");
        return id;
    }
}
