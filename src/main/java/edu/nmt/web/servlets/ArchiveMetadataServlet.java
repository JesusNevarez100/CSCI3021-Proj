package edu.nmt.web.servlets;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.nmt.web.services.InternetArchiveService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.Map;

@WebServlet("/api/archive/metadata/*")
public class ArchiveMetadataServlet extends HttpServlet {
    private final ObjectMapper json = new ObjectMapper();
    private final InternetArchiveService archive = new InternetArchiveService();
    @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json"); resp.setCharacterEncoding("UTF-8");
        if (!ArchiveSearchServlet.authenticated(req, resp)) return;
        String path = req.getPathInfo();
        if (path == null || path.length() < 2) { resp.setStatus(400); json.writeValue(resp.getWriter(), Map.of("success", false, "error", "Archive identifier is required.")); return; }
        try {
            JsonNode metadata = archive.metadata(path.substring(1));
            json.writeValue(resp.getWriter(), Map.of("success", true, "metadata", metadata, "reusePermitted", InternetArchiveService.isReusePermitted(metadata)));
        } catch (IllegalArgumentException e) { resp.setStatus(400); json.writeValue(resp.getWriter(), Map.of("success", false, "error", e.getMessage())); }
        catch (Exception e) { getServletContext().log("Internet Archive metadata lookup failed", e); resp.setStatus(502); json.writeValue(resp.getWriter(), Map.of("success", false, "error", "Could not retrieve item metadata.")); }
    }
}
