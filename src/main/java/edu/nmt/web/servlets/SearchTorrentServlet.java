package edu.nmt.web.servlets;

import edu.nmt.web.DatabaseConnection;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;

@WebServlet("/api/tools/torrents/search")
public class SearchTorrentServlet extends HttpServlet {

    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response)
            throws IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        // 1. Check authentication
        HttpSession session = request.getSession(false);

        if (session == null ||
                session.getAttribute("user_id") == null) {

            response.setStatus(401);

            mapper.writeValue(
                    response.getWriter(),
                    Map.of(
                            "success", false,
                            "error", "Authentication required"
                    )
            );

            return;
        }

        // 2. Retrieve and validate input
        String query = request.getParameter("q");

        if (query == null ||
                query.isBlank() ||
                query.length() > 100) {

            response.setStatus(400);

            mapper.writeValue(
                    response.getWriter(),
                    Map.of(
                            "success", false,
                            "error", "Invalid search query"
                    )
            );

            return;
        }

        Connection connection = null;
        PreparedStatement statement = null;
        ResultSet results = null;

        try {

            // 3. Connect to database
            connection = DatabaseConnection.getConnection();

            // 4. Prepare SQL query
            String sql = """
                SELECT id, title, category, file_size_bytes
                FROM torrents
                WHERE title LIKE ?
                   OR category LIKE ?
                LIMIT 50
                """;

            statement = connection.prepareStatement(sql);

            statement.setString(1, "%" + query + "%");
            statement.setString(2, "%" + query + "%");

            // 5. Execute query
            results = statement.executeQuery();

            List<Map<String, Object>> torrents =
                    new ArrayList<>();

            while (results.next()) {

                Map<String, Object> torrent =
                        new HashMap<>();

                torrent.put(
                        "torrentId",
                        results.getInt("id")
                );

                torrent.put(
                        "title",
                        results.getString("title")
                );

                torrent.put(
                        "category",
                        results.getString("category")
                );

                torrent.put(
                        "fileSize",
                        results.getString("file_size_bytes")
                );

                torrents.add(torrent);
            }

            // 6. Return JSON response
            mapper.writeValue(
                    response.getWriter(),
                    Map.of(
                            "success", true,
                            "results", torrents
                    )
            );

        } catch (Exception exception) {

            response.setStatus(500);

            mapper.writeValue(
                    response.getWriter(),
                    Map.of(
                            "success", false,
                            "error", "Database operation failed"
                    )
            );

            exception.printStackTrace();

        } finally {

            // 7. Close database resources
            try {
                if (results != null) results.close();
                if (statement != null) statement.close();
                if (connection != null) connection.close();

            } catch (Exception exception) {
                exception.printStackTrace();
            }
        }
    }
}