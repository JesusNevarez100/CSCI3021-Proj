package edu.nmt.web.servlets;

import edu.nmt.web.DatabaseConnection;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;

@WebServlet("/api/tools/torrents/safety")
public class CheckTorrentSafetyServlet extends HttpServlet {

    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response)
            throws IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        // 1. Check authentication
        HttpSession session = request.getSession(false);

        if (session == null ||
                session.getAttribute("userId") == null) {

            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);

            mapper.writeValue(
                    response.getWriter(),
                    Map.of(
                            "success", false,
                            "error", "Authentication required"
                    )
            );

            return;
        }

        // 2. Read the JSON request body
        Map<String, Object> requestBody;
        try {
            requestBody = mapper.readValue(
                    request.getReader(),
                    Map.class
            );
        } catch (IOException exception) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);

            mapper.writeValue(
                    response.getWriter(),
                    Map.of(
                            "success", false,
                            "error", "Invalid JSON request body"
                    )
            );

            return;
        }

        // 3. Validate the torrent ID
        Object torrentIdObj = requestBody.get("torrentId");
        if (torrentIdObj == null ||
                !(torrentIdObj instanceof Number) ||
                ((Number) torrentIdObj).intValue() <= 0) {

            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);

            mapper.writeValue(
                    response.getWriter(),
                    Map.of(
                            "success", false,
                            "error", "Valid torrentId is required"
                    )
            );

            return;
        }

        int torrentId = ((Number) torrentIdObj).intValue();

        // 4. Initialize database connection
        Connection connection = null;
        PreparedStatement statement = null;
        ResultSet results = null;

        try {
            connection = DatabaseConnection.getConnection();

            // 5. Get torrent information
            String sql = """
                    SELECT id, title, info_hash, verification_status, 
                           magnet_uri, source_url
                    FROM torrents
                    WHERE id = ?
                    """;

            statement = connection.prepareStatement(sql);
            statement.setInt(1, torrentId);

            results = statement.executeQuery();

            if (!results.next()) {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);

                mapper.writeValue(
                        response.getWriter(),
                        Map.of(
                                "success", false,
                                "error", "Torrent not found"
                        )
                );

                return;
            }

            // 6. Perform safety checks
            boolean isSafe = true;
            StringBuilder safetyReport = new StringBuilder();

            // Check verification status
            String verificationStatus = results.getString("verification_status");
            if ("flagged".equals(verificationStatus)) {
                isSafe = false;
                safetyReport.append("Warning: Torrent is flagged. ");
            } else if ("verified".equals(verificationStatus)) {
                safetyReport.append("Torrent has been verified. ");
            } else {
                safetyReport.append("Torrent is unverified. ");
            }

            // Check for magnet URI (indicates P2P content)
            String magnetUri = results.getString("magnet_uri");
            if (magnetUri != null && !magnetUri.isEmpty()) {
                safetyReport.append("Magnet URI available for direct downloading. ");
            }

            // Check for source URL
            String sourceUrl = results.getString("source_url");
            if (sourceUrl != null && !sourceUrl.isEmpty()) {
                safetyReport.append("Source URL available for verification. ");
            }

            // 7. Return safety results
            mapper.writeValue(
                    response.getWriter(),
                    Map.of(
                            "success", true,
                            "isSafe", isSafe,
                            "torrentId", torrentId,
                            "safetyReport", safetyReport.toString(),
                            "verificationStatus", verificationStatus
                    )
            );

        } catch (SQLException exception) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);

            mapper.writeValue(
                    response.getWriter(),
                    Map.of(
                            "success", false,
                            "error", "Database operation failed"
                    )
            );

            exception.printStackTrace();

        } finally {
            try {
                if (results != null) results.close();
                if (statement != null) statement.close();
                if (connection != null) connection.close();
            } catch (SQLException exception) {
                exception.printStackTrace();
            }
        }
    }
}
