package com.ecommerce.servlet;

import com.ecommerce.dao.UserDAO;
import com.ecommerce.model.User;
import com.ecommerce.util.PasswordUtil;
import com.ecommerce.validation.CustomerValidator;
import com.ecommerce.validation.ValidationException;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {
    private final UserDAO dao = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        try {
            String email = CustomerValidator.validateEmail(req.getParameter("email"));
            String password = req.getParameter("password");
            if (password == null || password.isEmpty() || password.length() > 72) {
                throw new ValidationException("Enter a valid password.");
            }
            User user = dao.findByEmail(email);
            if (user != null && PasswordUtil.matches(password, user.getPasswordHash())) {
                req.changeSessionId();
                req.getSession().setAttribute("user", user);
                resp.sendRedirect(req.getContextPath() +
                        ("ADMIN".equals(user.getRole()) ? "/admin/products" : "/products"));
            } else {
                req.setAttribute("error", "Email or password is incorrect.");
                doGet(req, resp);
            }
        } catch (ValidationException e) {
            req.setAttribute("error", e.getMessage());
            doGet(req, resp);
        } catch (Exception e) {
            throw new ServletException("Login failed.", e);
        }
    }
}
