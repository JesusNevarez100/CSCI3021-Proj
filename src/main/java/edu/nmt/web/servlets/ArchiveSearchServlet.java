package edu.nmt.web.servlets;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.nmt.web.services.InternetArchiveService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.Map;

@WebServlet("/api/archive/search")
public class ArchiveSearchServlet extends HttpServlet {
    private final ObjectMapper json = new ObjectMapper();
    private final InternetArchiveService archive = new InternetArchiveService();

    @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json"); resp.setCharacterEncoding("UTF-8");
        if (!authenticated(req, resp)) return;
        try {
            String query = req.getParameter("q");
            String type = req.getParameter("mediatype"); if (type == null || type.isBlank()) type = "all";
            int page = parse(req.getParameter("page"), 1), rows = parse(req.getParameter("rows"), 10);
            json.writeValue(resp.getWriter(), Map.of("success", true, "source", "Internet Archive", "results", archive.search(query, type, page, rows)));
        } catch (IllegalArgumentException e) { resp.setStatus(400); json.writeValue(resp.getWriter(), Map.of("success", false, "error", e.getMessage())); }
        catch (Exception e) { getServletContext().log("Internet Archive search failed", e); resp.setStatus(502); json.writeValue(resp.getWriter(), Map.of("success", false, "error", "Internet Archive search is temporarily unavailable.")); }
    }
    static boolean authenticated(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        if (session == null || !(session.getAttribute("userId") instanceof Number n) || n.intValue() <= 0) {
            resp.setStatus(401); new ObjectMapper().writeValue(resp.getWriter(), Map.of("success", false, "error", "Authentication required")); return false;
        }
        return true;
    }
    static int userId(HttpServletRequest req) { return ((Number) req.getSession(false).getAttribute("userId")).intValue(); }
    private static int parse(String value, int fallback) { try { return value == null ? fallback : Integer.parseInt(value); } catch (NumberFormatException e) { return -1; } }
}
