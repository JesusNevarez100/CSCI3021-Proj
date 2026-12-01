package edu.nmt.web.servlets;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.nmt.web.DatabaseConnection;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Base64;
import java.util.Map;

@WebServlet("/api/auth/*")
public class AuthServlet extends HttpServlet {
    private static final int ITERATIONS = 210_000;
    private static final SecureRandom RANDOM = new SecureRandom();
    private final ObjectMapper json = new ObjectMapper();

    @Override protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json"); resp.setCharacterEncoding("UTF-8");
        String action = req.getPathInfo();
        try {
            if ("/register".equals(action)) register(req, resp);
            else if ("/login".equals(action)) login(req, resp);
            else if ("/logout".equals(action)) logout(req, resp);
            else error(resp, 404, "Unknown authentication operation.");
        } catch (IllegalArgumentException e) { error(resp, 400, e.getMessage()); }
        catch (Exception e) { getServletContext().log("Authentication operation failed", e); error(resp, 500, "Authentication operation failed."); }
    }

    @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json"); resp.setCharacterEncoding("UTF-8");
        HttpSession session = req.getSession(false);
        if (session == null || !(session.getAttribute("userId") instanceof Number)) { error(resp, 401, "Not signed in."); return; }
        json.writeValue(resp.getWriter(), Map.of("success", true, "userId", session.getAttribute("userId"), "username", session.getAttribute("username")));
    }

    private void register(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        JsonNode body = json.readTree(req.getReader());
        String username = body == null ? null : body.path("username").asText(null);
        String email = body == null ? null : body.path("email").asText(null);
        String password = body == null ? null : body.path("password").asText(null);
        if (username == null || !username.matches("[A-Za-z0-9_]{3,32}")) throw new IllegalArgumentException("Username must be 3-32 characters using letters, numbers, or underscores.");
        if (email == null || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) throw new IllegalArgumentException("Enter a valid email address.");
        username = username.toLowerCase(java.util.Locale.ROOT);
        email = email.toLowerCase(java.util.Locale.ROOT);
        if (password == null || password.length() < 10 || password.length() > 128) throw new IllegalArgumentException("Password must be 10-128 characters.");
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement p = c.prepareStatement(
                "INSERT INTO user_info(username,email,password_hash) VALUES(?,?,?)", PreparedStatement.RETURN_GENERATED_KEYS)) {
            p.setString(1, username); p.setString(2, email); p.setString(3, hash(password.toCharArray())); p.executeUpdate();
            try (ResultSet rs = p.getGeneratedKeys()) { if (!rs.next()) throw new IllegalStateException("Could not create user."); createSession(req, resp, rs.getInt(1), username); }
        } catch (java.sql.SQLException e) {
            if (e.getMessage() != null && e.getMessage().toLowerCase().contains("unique")) throw new IllegalArgumentException("That username or email is already registered.");
            throw e;
        }
        resp.setStatus(201);
        json.writeValue(resp.getWriter(), Map.of("success", true, "message", "Account created.", "username", username));
    }

    private void login(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        JsonNode body = json.readTree(req.getReader());
        String identifier = body == null ? null : body.path("identifier").asText(null);
        String password = body == null ? null : body.path("password").asText(null);
        if (identifier == null || identifier.isBlank() || password == null) throw new IllegalArgumentException("Username/email and password are required.");
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement p = c.prepareStatement(
                "SELECT user_id,username,password_hash FROM user_info WHERE username=? COLLATE NOCASE OR email=? COLLATE NOCASE")) {
            p.setString(1, identifier.trim()); p.setString(2, identifier.trim());
            try (ResultSet rs = p.executeQuery()) {
                if (!rs.next() || !verify(password.toCharArray(), rs.getString("password_hash"))) { error(resp, 401, "Invalid username/email or password."); return; }
                createSession(req, resp, rs.getInt("user_id"), rs.getString("username"));
            }
        }
        json.writeValue(resp.getWriter(), Map.of("success", true, "message", "Signed in.", "username", req.getSession(false).getAttribute("username")));
    }

    private void logout(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false); if (session != null) session.invalidate();
        json.writeValue(resp.getWriter(), Map.of("success", true, "message", "Signed out."));
    }

    private static void createSession(HttpServletRequest req, HttpServletResponse resp, int userId, String username) {
        HttpSession old = req.getSession(false); if (old != null) old.invalidate();
        HttpSession session = req.getSession(true); session.setAttribute("userId", userId); session.setAttribute("username", username);
        session.setMaxInactiveInterval(60 * 60 * 12);
        // Tomcat issues the JSESSIONID cookie. META-INF/context.xml sets SameSite=Lax.

    }

    private static String hash(char[] password) throws Exception {
        byte[] salt = new byte[16]; RANDOM.nextBytes(salt);
        PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, 256);
        try {
            byte[] derived = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            return "pbkdf2$" + ITERATIONS + "$" + Base64.getEncoder().encodeToString(salt) + "$" + Base64.getEncoder().encodeToString(derived);
        } finally {
            spec.clearPassword(); java.util.Arrays.fill(password, '\0');
        }
    }

    private static boolean verify(char[] password, String stored) throws Exception {
        try {
            if (stored == null || !stored.startsWith("pbkdf2$")) return false;
            String[] parts = stored.split("\\$"); if (parts.length != 4) return false;
            int iterations = Integer.parseInt(parts[1]); if (iterations < 100_000 || iterations > 1_000_000) return false;
            byte[] salt = Base64.getDecoder().decode(parts[2]); byte[] expected = Base64.getDecoder().decode(parts[3]);
            PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, expected.length * 8);
            try {
                byte[] actual = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
                return MessageDigest.isEqual(expected, actual);
            } finally { spec.clearPassword(); }
        } finally { java.util.Arrays.fill(password, '\0'); }
    }

    private void error(HttpServletResponse resp, int status, String message) throws IOException { resp.setStatus(status); json.writeValue(resp.getWriter(), Map.of("success", false, "error", message)); }
}
