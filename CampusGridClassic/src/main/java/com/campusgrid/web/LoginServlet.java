package com.campusgrid.web;

import com.campusgrid.model.LoginUser;
import com.campusgrid.service.AuthService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {
    private final AuthService auth = new AuthService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        res.setHeader("Cache-Control", "no-store");
        req.getRequestDispatcher("/WEB-INF/jsp/login.jsp").forward(req, res);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String username = req.getParameter("username");
        String password = req.getParameter("password");
        LoginUser user = username == null || password == null ? null : auth.authenticate(username, password);
        if (user == null) {
            res.sendRedirect(req.getContextPath() + "/login?error");
            return;
        }
        HttpSession old = req.getSession(false);
        if (old != null) old.invalidate(); // a new session on every sign-in
        HttpSession session = req.getSession(true);
        session.setAttribute("user", user);
        res.sendRedirect(req.getContextPath() + "/");
    }
}
