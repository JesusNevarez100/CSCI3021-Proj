package edu.nmt.web.servlets;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.nmt.web.services.ArchiveDownloadService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.Map;

@WebServlet("/api/archive/download")
public class ArchiveDownloadServlet extends HttpServlet {
    private final ObjectMapper json = new ObjectMapper();
    private final ArchiveDownloadService downloads = new ArchiveDownloadService();

    @Override protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json"); resp.setCharacterEncoding("UTF-8");
        if (!ArchiveSearchServlet.authenticated(req, resp)) return;
        try {
            JsonNode body = json.readTree(req.getReader());
            String identifier = body == null ? null : body.path("identifier").asText(null);
            json.writeValue(resp.getWriter(), downloads.start(ArchiveSearchServlet.userId(req), identifier));
        } catch (ArchiveDownloadService.RightsDeniedException e) {
            resp.setStatus(403); json.writeValue(resp.getWriter(), Map.of("success", false, "error", e.getMessage()));
        } catch (IllegalArgumentException e) {
            resp.setStatus(400); json.writeValue(resp.getWriter(), Map.of("success", false, "error", e.getMessage()));
        } catch (Exception e) {
            getServletContext().log("Archive download request failed", e); resp.setStatus(502);
            json.writeValue(resp.getWriter(), Map.of("success", false, "error", "Unable to start this download. Check the archive torrent and qBittorrent service configuration."));
        }
    }
}
