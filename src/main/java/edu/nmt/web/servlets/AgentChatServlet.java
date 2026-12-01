package edu.nmt.web.servlets;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.nmt.web.services.OpenRouterAgentService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.Map;

@WebServlet("/api/agent/chat")
public class AgentChatServlet extends HttpServlet {
    private final ObjectMapper json = new ObjectMapper();
    private final OpenRouterAgentService agent = new OpenRouterAgentService();

    @Override protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json"); resp.setCharacterEncoding("UTF-8");
        if (!ArchiveSearchServlet.authenticated(req, resp)) return;
        try {
            JsonNode body = json.readTree(req.getReader());
            String message = body == null ? null : body.path("message").asText(null);
            String reply = agent.chat(ArchiveSearchServlet.userId(req), message, req.getSession(false));
            json.writeValue(resp.getWriter(), Map.of("success", true, "reply", reply));
        } catch (IllegalArgumentException e) { resp.setStatus(400); json.writeValue(resp.getWriter(), Map.of("success", false, "error", e.getMessage())); }
        catch (IllegalStateException e) { resp.setStatus(503); json.writeValue(resp.getWriter(), Map.of("success", false, "error", e.getMessage())); }
        catch (Exception e) { getServletContext().log("OpenRouter agent request failed", e); resp.setStatus(502); json.writeValue(resp.getWriter(), Map.of("success", false, "error", "The AI agent is temporarily unavailable.")); }
    }
}
