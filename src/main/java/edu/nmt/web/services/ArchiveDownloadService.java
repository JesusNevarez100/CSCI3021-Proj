package edu.nmt.web.services;

import com.fasterxml.jackson.databind.JsonNode;
import edu.nmt.web.DatabaseConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.LinkedHashMap;
import java.util.Map;

/** Enforces item rights and user ownership before submitting an Archive torrent. */
public final class ArchiveDownloadService {
    private final InternetArchiveService archive = new InternetArchiveService();
    private final QBittorrentService qbt = new QBittorrentService();

    public Map<String, Object> start(int userId, String identifier) throws Exception {
        InternetArchiveService.validateIdentifier(identifier);
        JsonNode metadata = archive.metadata(identifier);
        if (!InternetArchiveService.isReusePermitted(metadata)) throw new RightsDeniedException("The item's metadata does not establish an allowlisted public-domain or reuse license. No download was started.");
        String title = metadata.path("metadata").path("title").asText(identifier);
        String torrentUrl = archive.findArchiveTorrentUrl(identifier, metadata);

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement existing = connection.prepareStatement("SELECT download_id,status FROM downloads WHERE user_id=? AND archive_identifier=?")) {
            existing.setInt(1, userId); existing.setString(2, identifier);
            try (ResultSet rs = existing.executeQuery()) {
                if (rs.next()) return Map.of("success", true, "alreadyRequested", true, "downloadId", rs.getInt("download_id"), "status", rs.getString("status"));
            }
        }

        String savePath = "/downloads/archive/" + identifier;
        qbt.addTorrent(torrentUrl, identifier);
        int downloadId;
        try (Connection connection = DatabaseConnection.getConnection(); PreparedStatement insert = connection.prepareStatement(
                "INSERT INTO downloads(user_id,archive_identifier,title,status,save_path) VALUES(?,?,?,'queued',?) ON CONFLICT(user_id,archive_identifier) DO NOTHING", PreparedStatement.RETURN_GENERATED_KEYS)) {
            insert.setInt(1, userId); insert.setString(2, identifier); insert.setString(3, title); insert.setString(4, savePath);
            int inserted = insert.executeUpdate();
            if (inserted == 0) {
                try (PreparedStatement existing = connection.prepareStatement("SELECT download_id,status FROM downloads WHERE user_id=? AND archive_identifier=?")) {
                    existing.setInt(1, userId); existing.setString(2, identifier);
                    try (ResultSet rs = existing.executeQuery()) {
                        if (rs.next()) return Map.of("success", true, "alreadyRequested", true, "downloadId", rs.getInt("download_id"), "status", rs.getString("status"));
                    }
                }
                throw new IllegalStateException("Could not record the download.");
            }
            try (ResultSet keys = insert.getGeneratedKeys()) { if (!keys.next()) throw new IllegalStateException("Could not record the download."); downloadId = keys.getInt(1); }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true); result.put("downloadId", downloadId); result.put("identifier", identifier);
        result.put("title", title); result.put("status", "queued"); result.put("message", "Torrent submitted to the server-side download client.");
        return result;
    }

    public static final class RightsDeniedException extends Exception {
        public RightsDeniedException(String message) { super(message); }
    }
}
