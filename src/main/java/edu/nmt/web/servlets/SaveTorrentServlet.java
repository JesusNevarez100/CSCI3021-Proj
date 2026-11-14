package edu.nmt.web.servlets;

import edu.nmt.web.DatabaseConnection;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;

@WebServlet("/api/tools/torrents/save")
public class SaveTorrentServlet extends HttpServlet {

    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response)
            throws IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        // 1. Check whether the user is logged in.
        HttpSession session = request.getSession(false);

        if (session == null ||
                !(session.getAttribute("userId") instanceof Number)) {

            response.setStatus(
                    HttpServletResponse.SC_UNAUTHORIZED
            );

            mapper.writeValue(
                    response.getWriter(),
                    Map.of(
                            "success", false,
                            "error", "Authentication required"
                    )
            );

            return;
        }

        // 2. Retrieve the logged-in user's ID.
        int userId = ((Number) session.getAttribute("userId")).intValue();

        if (userId <= 0) {
            response.setStatus(
                    HttpServletResponse.SC_UNAUTHORIZED
            );

            mapper.writeValue(
                    response.getWriter(),
                    Map.of(
                            "success", false,
                            "error", "Invalid user session"
                    )
            );

            return;
        }

        // 3. Read the JSON request body.
        JsonNode requestBody;

        try {
            requestBody = mapper.readTree(request.getReader());

        } catch (IOException exception) {

            response.setStatus(
                    HttpServletResponse.SC_BAD_REQUEST
            );

            mapper.writeValue(
                    response.getWriter(),
                    Map.of(
                            "success", false,
                            "error", "Invalid JSON request body"
                    )
            );

            return;
        }

        // 4. Validate the torrent ID.
        if (requestBody == null ||
                !requestBody.has("torrentId") ||
                !requestBody.get("torrentId").isIntegralNumber() ||
                !requestBody.get("torrentId").canConvertToInt()) {

            response.setStatus(
                    HttpServletResponse.SC_BAD_REQUEST
            );

            mapper.writeValue(
                    response.getWriter(),
                    Map.of(
                            "success", false,
                            "error", "A valid torrentId is required"
                    )
            );

            return;
        }

        int torrentId = requestBody.get("torrentId").asInt();

        if (torrentId <= 0) {
            response.setStatus(
                    HttpServletResponse.SC_BAD_REQUEST
            );

            mapper.writeValue(
                    response.getWriter(),
                    Map.of(
                            "success", false,
                            "error", "Torrent ID must be greater than zero"
                    )
            );

            return;
        }

        // 5. Initialize database connection.
        Connection connection = null;

        try {

            // 6. Connect to the database.
            connection = DatabaseConnection.getConnection();

            // 7. Verify that the user exists.
            String userSql = """
                    SELECT user_id
                    FROM user_info
                    WHERE user_id = ?
                    """;

            try (PreparedStatement userStatement =
                         connection.prepareStatement(userSql)) {

                userStatement.setInt(1, userId);

                try (ResultSet userResults =
                             userStatement.executeQuery()) {

                    if (!userResults.next()) {
                        response.setStatus(
                                HttpServletResponse.SC_UNAUTHORIZED
                        );

                        mapper.writeValue(
                                response.getWriter(),
                                Map.of(
                                        "success", false,
                                        "error", "User account not found"
                                )
                        );

                        return;
                    }
                }
            }

            // 8. Verify that the torrent exists.
            String torrentSql = """
                    SELECT id
                    FROM torrents
                    WHERE id = ?
                    """;

            try (PreparedStatement torrentStatement =
                         connection.prepareStatement(torrentSql)) {

                torrentStatement.setInt(1, torrentId);

                try (ResultSet torrentResults =
                             torrentStatement.executeQuery()) {

                    if (!torrentResults.next()) {
                        response.setStatus(
                                HttpServletResponse.SC_NOT_FOUND
                        );

                        mapper.writeValue(
                                response.getWriter(),
                                Map.of(
                                        "success", false,
                                        "error", "Torrent not found"
                                )
                        );

                        return;
                    }
                }
            }

            // 9. Insert the saved torrent.
            // ON CONFLICT prevents duplicate user/torrent combinations.
            String insertSql = """
                    INSERT INTO saved_torrents (
                        user_id,
                        torrent_id
                    )
                    VALUES (?, ?)
                    ON CONFLICT(user_id, torrent_id) DO NOTHING
                    """;

            try (PreparedStatement insertStatement =
                         connection.prepareStatement(insertSql)) {

                insertStatement.setInt(1, userId);
                insertStatement.setInt(2, torrentId);

                int rowsInserted = insertStatement.executeUpdate();

                // 10. Check whether the torrent was already saved.
                if (rowsInserted == 0) {
                    response.setStatus(
                            HttpServletResponse.SC_CONFLICT
                    );

                    mapper.writeValue(
                            response.getWriter(),
                            Map.of(
                                    "success", false,
                                    "error", "Torrent is already saved"
                            )
                    );

                    return;
                }
            }

            // 11. Return successful response.
            response.setStatus(
                    HttpServletResponse.SC_CREATED
            );

            mapper.writeValue(
                    response.getWriter(),
                    Map.of(
                            "success", true,
                            "message", "Torrent saved successfully",
                            "userId", userId,
                            "torrentId", torrentId
                    )
            );

        } catch (SQLException exception) {

            // 12. Handle database errors.
            response.setStatus(
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR
            );

            mapper.writeValue(
                    response.getWriter(),
                    Map.of(
                            "success", false,
                            "error", "Database operation failed"
                    )
            );

            exception.printStackTrace();

        } finally {

            // 13. Close the database connection.
            if (connection != null) {
                try {
                    connection.close();

                } catch (SQLException exception) {
                    exception.printStackTrace();
                }
            }
        }
    }
}