package edu.nmt.web.servlets;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.nmt.web.DatabaseConnection;
import edu.nmt.web.services.QBittorrentService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@WebServlet("/api/downloads")
public class DownloadListServlet extends HttpServlet {
    private final ObjectMapper json = new ObjectMapper();
    private final QBittorrentService qbt = new QBittorrentService();
    @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json"); resp.setCharacterEncoding("UTF-8");
        if (!ArchiveSearchServlet.authenticated(req, resp)) return;
        int userId = ArchiveSearchServlet.userId(req);
        try {
            Map<String, JsonNode> bySavePath = new LinkedHashMap<>();
            try {
                JsonNode live = qbt.torrentsInOpenRelayCategory();
                for (JsonNode torrent : live) bySavePath.put(torrent.path("save_path").asText(), torrent);
            } catch (Exception e) { getServletContext().log("qBittorrent status unavailable; returning stored status", e); }
            List<Map<String, Object>> items = new ArrayList<>();
            try (Connection c = DatabaseConnection.getConnection(); PreparedStatement p = c.prepareStatement(
                    "SELECT download_id,archive_identifier,title,status,save_path,created_at FROM downloads WHERE user_id=? ORDER BY created_at DESC")) {
                p.setInt(1, userId);
                List<Map<String, Object>> records = new ArrayList<>();
                try (ResultSet rs = p.executeQuery()) {
                    while (rs.next()) {
                        Map<String, Object> record = new LinkedHashMap<>();
                        record.put("downloadId", rs.getInt("download_id"));
                        record.put("identifier", rs.getString("archive_identifier"));
                        record.put("title", rs.getString("title"));
                        record.put("status", rs.getString("status"));
                        record.put("savePath", rs.getString("save_path"));
                        record.put("createdAt", rs.getString("created_at"));
                        records.add(record);
                    }
                }
                for (Map<String, Object> record : records) {
                    String identifier = (String) record.get("identifier");
                    String status = (String) record.get("status");
                    String hash = null;
                    JsonNode liveTorrent = null;
                    for (Map.Entry<String, JsonNode> entry : bySavePath.entrySet()) {
                        String qbtPath = entry.getKey().replace('\\', '/');
                        while (qbtPath.endsWith("/")) qbtPath = qbtPath.substring(0, qbtPath.length() - 1);
                        if (qbtPath.endsWith("/" + identifier)) {
                            JsonNode torrent = entry.getValue();
                            liveTorrent = torrent;
                            status = normalizeStatus(torrent.path("state").asText(status));
                            hash = torrent.path("hash").asText(null);
                            break;
                        }
                    }
                    try (PreparedStatement update = c.prepareStatement("UPDATE downloads SET status=?,qbt_hash=COALESCE(?,qbt_hash) WHERE download_id=? AND user_id=?")) {
                        update.setString(1, status); update.setString(2, hash); update.setInt(3, (Integer) record.get("downloadId")); update.setInt(4, userId); update.executeUpdate();
                    }
                    record.remove("savePath"); record.put("status", status);
                    if (liveTorrent != null) {
                        record.put("progress", liveTorrent.path("progress").asDouble(0.0) * 100.0);
                        record.put("downloadSpeedBytesPerSecond", liveTorrent.path("dlspeed").asLong(0));
                        record.put("downloadedBytes", liveTorrent.path("downloaded").asLong(0));
                        record.put("totalSizeBytes", liveTorrent.path("total_size").asLong(liveTorrent.path("size").asLong(0)));
                    }
                    items.add(record);
                }
            }
            json.writeValue(resp.getWriter(), Map.of("success", true, "downloads", items));
        } catch (Exception e) { getServletContext().log("Could not list user downloads", e); resp.setStatus(500); json.writeValue(resp.getWriter(), Map.of("success", false, "error", "Could not retrieve downloads.")); }
    }
    private static String normalizeStatus(String state) {
        return switch (state) {
            case "downloading", "forcedDL", "metaDL" -> "downloading";
            case "stalledDL", "queuedDL" -> "queued";
            case "uploading", "forcedUP", "queuedUP", "stalledUP" -> "seeding";
            case "pausedDL", "pausedUP" -> "paused";
            case "checkingDL", "checkingUP", "checkingResumeData" -> "checking";
            case "error", "missingFiles" -> "error";
            case "moving" -> "moving";
            case "allocating" -> "allocating";
            default -> state;
        };
    }
}
