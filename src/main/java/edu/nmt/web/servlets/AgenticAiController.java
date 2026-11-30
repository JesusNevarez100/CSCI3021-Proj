package edu.nmt.web.servlets;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.nmt.web.services.AgenticAiService;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Map;

/**
 * Controller for the agentic AI functionality.
 * Provides endpoints for agent-based torrent operations.
 */
@WebServlet("/api/agent/*")
public class AgenticAiController extends HttpServlet {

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

        // 2. Get the user ID
        int userId = ((Number) session.getAttribute("userId")).intValue();

        // 3. Read request body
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

        // 4. Get the user's request
        Object requestObj = requestBody.get("request");
        if (requestObj == null || !(requestObj instanceof String) ||
                ((String) requestObj).isBlank()) {

            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);

            mapper.writeValue(
                    response.getWriter(),
                    Map.of(
                            "success", false,
                            "error", "A valid request is required"
                    )
            );

            return;
        }

        String userRequest = (String) requestObj;

        // 5. Validate the request length
        if (userRequest.length() > 1000) {

            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);

            mapper.writeValue(
                    response.getWriter(),
                    Map.of(
                            "success", false,
                            "error", "Request is too long (max 1000 characters)"
                    )
            );

            return;
        }

        // 6. Create and execute the agent service
        AgenticAiService agent = new AgenticAiService(userId);

        Map<String, Object> result;
        try {
            result = agent.executePlanActObserve(userRequest);
        } catch (Exception exception) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);

            mapper.writeValue(
                    response.getWriter(),
                    Map.of(
                            "success", false,
                            "error", "Agent execution failed"
                    )
            );

            exception.printStackTrace();
            return;
        }

        // 7. Return the result
        response.setStatus(
                (Boolean) result.get("success")
                        ? HttpServletResponse.SC_OK
                        : HttpServletResponse.SC_PARTIAL_CONTENT
        );

        mapper.writeValue(
                response.getWriter(),
                result
        );
    }

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response)
            throws IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        // Check authentication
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

        // Get the user ID
        int userId = ((Number) session.getAttribute("userId")).intValue();

        // Return agent help/info
        mapper.writeValue(
                response.getWriter(),
                Map.of(
                        "success", true,
                        "userId", userId,
                        "message", "Agentic AI controller active",
                        "endpoints", Map.of(
                                "POST", "/api/agent",
                                "description", "Execute agent plan-act-observe loop"
                        ),
                        "toolsAvailable", new String[]{
                                "search_torrents",
                                "get_torrent_details",
                                "check_torrent_safety",
                                "save_torrent"
                        }
                )
        );
    }
}
