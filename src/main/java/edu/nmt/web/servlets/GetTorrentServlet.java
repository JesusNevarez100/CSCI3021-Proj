package edu.nmt.web.servlets;

import edu.nmt.web.DatabaseConnection;
import edu.nmt.web.models.Torrent;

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

@WebServlet("/api/tools/torrents/*")
public class GetTorrentServlet extends HttpServlet {

    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response)
            throws IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        // 1. Check whether the user is logged in.
        HttpSession session = request.getSession(false);

        if (session == null ||
                session.getAttribute("userId") == null) {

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

        // 2. Retrieve the torrent ID from the URL.
        String path = request.getPathInfo();

        if (path == null || !path.matches("/[0-9]+")) {

            response.setStatus(
                    HttpServletResponse.SC_BAD_REQUEST
            );

            mapper.writeValue(
                    response.getWriter(),
                    Map.of(
                            "success", false,
                            "error", "Invalid torrent ID"
                    )
            );

            return;
        }

        // 3. Convert the ID into an integer.
        int torrentId;

        try {

            torrentId = Integer.parseInt(path.substring(1));

            if (torrentId <= 0) {
                throw new NumberFormatException();
            }

        } catch (NumberFormatException exception) {

            response.setStatus(
                    HttpServletResponse.SC_BAD_REQUEST
            );

            mapper.writeValue(
                    response.getWriter(),
                    Map.of(
                            "success", false,
                            "error", "Invalid torrent ID"
                    )
            );

            return;
        }

        // 4. Initialize database resources.
        Connection connection = null;
        PreparedStatement statement = null;
        ResultSet results = null;

        try {

            // 5. Establish database connection.
            connection = DatabaseConnection.getConnection();

            // 6. Prepare SQL query.
            String sql = """
                    SELECT
                        id,
                        title,
                        description,
                        category,
                        file_size_bytes,
                        info_hash,
                        magnet_uri,
                        source_url,
                        verification_status,
                        created_at
                    FROM torrents
                    WHERE id = ?
                    """;

            statement = connection.prepareStatement(sql);

            statement.setInt(1, torrentId);

            // 7. Execute the query.
            results = statement.executeQuery();

            // 8. Check whether the torrent exists.
            if (!results.next()) {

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

            // 9. Create and populate Torrent object.
            Torrent torrent = new Torrent();

            torrent.setId(results.getInt("id"));
            torrent.setTitle(results.getString("title"));
            torrent.setDescription(results.getString("description"));
            torrent.setCategory(results.getString("category"));
            torrent.setFileSizeBytes(
                    results.getLong("file_size_bytes")
            );
            torrent.setInfoHash(results.getString("info_hash"));
            torrent.setMagnetUri(results.getString("magnet_uri"));
            torrent.setSourceUrl(results.getString("source_url"));
            torrent.setVerificationStatus(
                    results.getString("verification_status")
            );
            torrent.setCreatedAt(results.getString("created_at"));

            // 10. Return successful JSON response.
            mapper.writeValue(
                    response.getWriter(),
                    Map.of(
                            "success", true,
                            "torrent", torrent
                    )
            );

        } catch (SQLException exception) {

            // 11. Handle database errors.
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

        } catch (Exception exception) {

            response.setStatus(
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR
            );

            mapper.writeValue(
                    response.getWriter(),
                    Map.of(
                            "success", false,
                            "error", "An unexpected error occurred"
                    )
            );

            exception.printStackTrace();

        } finally {

            // 12. Close database resources.
            try {

                if (results != null) {
                    results.close();
                }

                if (statement != null) {
                    statement.close();
                }

                if (connection != null) {
                    connection.close();
                }

            } catch (SQLException exception) {
                exception.printStackTrace();
            }
        }
    }
}