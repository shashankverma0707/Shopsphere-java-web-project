package com.ecommerce.servlet;

import com.ecommerce.dao.DbConnection;
import com.ecommerce.util.PasswordUtil;
import com.ecommerce.validation.CustomerValidator;
import com.ecommerce.validation.ValidationException;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

@WebServlet("/register")
public class RegisterServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.getRequestDispatcher("/WEB-INF/views/register.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        try {
            CustomerValidator.Registration input = CustomerValidator.validateRegistration(
                    req.getParameter("name"), req.getParameter("email"), req.getParameter("password"));
            String sql = "INSERT INTO users(name,email,password_hash,role) VALUES(?,?,?,'CUSTOMER')";
            try (Connection c = DbConnection.get(); PreparedStatement p = c.prepareStatement(sql)) {
                p.setString(1, input.name());
                p.setString(2, input.email());
                p.setString(3, PasswordUtil.hash(input.password()));
                p.executeUpdate();
            }
            resp.sendRedirect(req.getContextPath() + "/login?registered=1");
        } catch (ValidationException e) {
            req.setAttribute("error", e.getMessage());
            doGet(req, resp);
        } catch (SQLException e) {
            if (e.getSQLState() != null && e.getSQLState().startsWith("23")) {
                req.setAttribute("error", "That email address is already registered.");
                doGet(req, resp);
            } else {
                throw new ServletException("Could not register account.", e);
            }
        }
    }
}
