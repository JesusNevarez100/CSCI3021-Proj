package edu.nmt.web.servlets;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.nmt.web.DatabaseConnection;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Lists and streams only files beneath a download directory owned by the signed-in user. */
@WebServlet("/api/downloads/*")
public class DownloadFilesServlet extends HttpServlet {
    private final ObjectMapper json = new ObjectMapper();

    @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!ArchiveSearchServlet.authenticated(req, resp)) return;
        String[] parts = req.getPathInfo() == null ? new String[0] : req.getPathInfo().split("/");
        if (parts.length < 2 || !parts[1].matches("[0-9]+")) { jsonError(resp, 400, "Expected /{downloadId}/files or /{downloadId}/file."); return; }
        int downloadId;
        try { downloadId = Integer.parseInt(parts[1]); } catch (NumberFormatException e) { jsonError(resp, 400, "Invalid download ID."); return; }
        int userId = ArchiveSearchServlet.userId(req);
        try {
            Path directory = ownedDirectory(userId, downloadId);
            if (directory == null) { jsonError(resp, 404, "Download not found."); return; }
            if (parts.length == 3 && "files".equals(parts[2])) { listFiles(directory, resp); return; }
            if (parts.length == 3 && "file".equals(parts[2])) { streamFile(directory, req.getParameter("path"), resp); return; }
            jsonError(resp, 404, "Unknown download operation.");
        } catch (Exception e) { getServletContext().log("Download file operation failed", e); jsonError(resp, 500, "Could not access this download."); }
    }

    private Path ownedDirectory(int userId, int downloadId) throws Exception {
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement p = c.prepareStatement("SELECT save_path FROM downloads WHERE download_id=? AND user_id=?")) {
            p.setInt(1, downloadId); p.setInt(2, userId);
            try (ResultSet rs = p.executeQuery()) { if (!rs.next()) return null; return Path.of(rs.getString("save_path")).toAbsolutePath().normalize(); }
        }
    }

    private void listFiles(Path directory, HttpServletResponse resp) throws Exception {
        List<Map<String, Object>> files = new ArrayList<>();
        if (Files.isDirectory(directory)) try (var paths = Files.walk(directory)) {
            paths.filter(path -> Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)).limit(5000).forEach(path -> {
                Map<String, Object> file = new java.util.LinkedHashMap<>();
                file.put("path", directory.relativize(path).toString().replace('\\', '/'));
                try { file.put("sizeBytes", Files.size(path)); } catch (IOException ignored) { file.put("sizeBytes", 0); }
                files.add(file);
            });
        }
        resp.setContentType("application/json"); resp.setCharacterEncoding("UTF-8");
        json.writeValue(resp.getWriter(), Map.of("success", true, "files", files));
    }

    private void streamFile(Path directory, String relative, HttpServletResponse resp) throws Exception {
        if (relative == null || relative.isBlank()) { jsonError(resp, 400, "A relative file path is required."); return; }
        Path root = directory.toAbsolutePath().normalize();
        if (!Files.isDirectory(root)) { jsonError(resp, 404, "Download files are not available yet."); return; }
        Path file = root.resolve(relative).normalize();
        if (!file.startsWith(root) || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS) || Files.isSymbolicLink(file)) { jsonError(resp, 404, "File not found."); return; }
        Path realRoot = root.toRealPath();
        Path realFile = file.toRealPath();
        if (!realFile.startsWith(realRoot)) { jsonError(resp, 404, "File not found."); return; }
        file = realFile;
        String name = file.getFileName().toString().replaceAll("[\\r\\n\\\"]", "_");
        String type = Files.probeContentType(file);
        resp.setContentType(type == null ? "application/octet-stream" : type);
        resp.setHeader("Content-Disposition", "attachment; filename=\"" + name + "\"");
        resp.setContentLengthLong(Files.size(file));
        try (var input = Files.newInputStream(file); var output = resp.getOutputStream()) { input.transferTo(output); }
    }

    private void jsonError(HttpServletResponse resp, int status, String message) throws IOException {
        resp.setStatus(status); resp.setContentType("application/json"); resp.setCharacterEncoding("UTF-8");
        json.writeValue(resp.getWriter(), Map.of("success", false, "error", message));
    }
}
