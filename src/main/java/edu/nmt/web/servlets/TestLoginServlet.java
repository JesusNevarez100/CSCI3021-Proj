package edu.nmt.web.servlets;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

@WebServlet("/api/dev/test-login")
public class TestLoginServlet extends HttpServlet {

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response)
            throws IOException {

        if (!"true".equalsIgnoreCase(System.getenv("ENABLE_DEV_LOGIN"))) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        // Development-only helper. Replace with real account authentication before production.
        // Create a new session or retrieve an existing one.
        HttpSession session = request.getSession(true);

        // Assign a test user ID.
        session.setAttribute("userId", 1);
        session.setAttribute("username", "admin");

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        response.getWriter().write(
                "{\"success\":true,\"message\":\"Test session created\"}"
        );
    }
}