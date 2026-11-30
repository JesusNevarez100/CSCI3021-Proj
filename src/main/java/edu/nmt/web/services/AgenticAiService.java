package edu.nmt.web.services;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.nmt.web.utils.AgentLogWriter;
import edu.nmt.web.utils.ConfigLoader;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Main service for the agentic AI component.
 * Implements the plan-act-observe loop for torrent operations.
 */
public class AgenticAiService {

    private static final String API_TOOLS_PREFIX = "/api/tools";

    private final int userId;
    private final ObjectMapper mapper;
    private final List<String> observations;
    private final List<Map<String, Object>> actionLog;
    private final String baseUrl;

    public AgenticAiService(int userId) {
        this.userId = userId;
        this.mapper = new ObjectMapper();
        this.observations = new ArrayList<>();
        this.actionLog = new ArrayList<>();
        this.baseUrl = ConfigLoader.getApiBaseUrl();
    }

    /**
     * Executes the plan-act-observe loop for a user request.
     *
     * @param userRequest The user's request to fulfill
     * @return A map containing the results and any errors
     */
    public Map<String, Object> executePlanActObserve(String userRequest) {
        Map<String, Object> result = new HashMap<>();

        // Step 1: Generate plan
        String availableTools = """
                [
                  {
                    "name": "search_torrents",
                    "description": "Search for torrents by query",
                    "parameters": ["query"]
                  },
                  {
                    "name": "get_torrent_details",
                    "description": "Get detailed information about a specific torrent",
                    "parameters": ["torrentId"]
                  },
                  {
                    "name": "check_torrent_safety",
                    "description": "Check if a torrent is safe to download",
                    "parameters": ["torrentId"]
                  },
                  {
                    "name": "save_torrent",
                    "description": "Save a torrent to the user's saved list",
                    "parameters": ["torrentId"]
                  }
                ]
                """;

        String planJson = generatePlan(userRequest, availableTools);
        if (planJson == null) {
            result.put("success", false);
            result.put("error", "Failed to generate plan");
            return result;
        }

        // Parse the plan
        List<Map<String, Object>> plan;
        try {
            plan = mapper.readValue(
                    planJson,
                    new TypeReference<List<Map<String, Object>>>() {}
            );
        } catch (IOException e) {
            result.put("success", false);
            result.put("error", "Failed to parse plan");
            return result;
        }

        // Step 2: Execute actions and observe
        List<Map<String, Object>> actionResults = new ArrayList<>();
        boolean allActionsSuccessful = true;

        for (Map<String, Object> action : plan) {
            String toolName = (String) action.get("tool");
            Map<String, Object> input = (Map<String, Object>) action.get("input");

            Map<String, Object> actionResult = executeTool(toolName, input);
            actionResults.add(actionResult);

            if (!(Boolean) actionResult.get("success")) {
                allActionsSuccessful = false;
            }

            // Store observation for next iteration
            observations.add(String.format(
                    "Tool %s returned: %s",
                    toolName,
                    actionResult.get("result")
            ));
        }

        // Step 3: Generate final response
        String finalResponse = generateFinalResponse(
                userRequest,
                actionResults
        );

        result.put("success", allActionsSuccessful);
        result.put("userRequest", userRequest);
        result.put("actions", plan);
        result.put("actionResults", actionResults);
        result.put("finalResponse", finalResponse);

        return result;
    }

    /**
     * Generates a plan using the LLM API.
     */
    private String generatePlan(String userRequest, String availableTools) {
        String prompt = String.format(
                """
                You are an AI agent that helps users search for and manage torrents.
                
                Available tools:
                %s
                
                User's request: "%s"
                
                Create a step-by-step plan of tool calls to accomplish the user's request.
                Return ONLY a JSON array of objects, each with "tool" and "input" keys.
                Example: [{"tool": "search_torrents", "input": {"query": "ubuntu linux"}}]
                
                Do not include any explanations or markdown formatting.
                """,
                availableTools,
                userRequest
        );

        return callGeminiApi(prompt);
    }

    /**
     * Executes a tool call and returns the result.
     */
    private Map<String, Object> executeTool(String toolName, Map<String, Object> input) {
        Map<String, Object> result = new HashMap<>();

        try {
            String response = callToolEndpoint(toolName, input);
            result.put("success", true);
            result.put("tool", toolName);
            result.put("input", input);
            result.put("result", response);

            // Log the action
            AgentLogWriter.logAgentAction(
                    userId,
                    toolName,
                    mapper.writeValueAsString(input),
                    response
            );

            // Store observation
            observations.add(String.format(
                    "Tool %s executed with input %s and returned: %s",
                    toolName,
                    input,
                    response
            ));

        } catch (Exception e) {
            result.put("success", false);
            result.put("error", e.getMessage());
            e.printStackTrace();
        }

        return result;
    }

    /**
     * Calls the appropriate tool endpoint.
     */
    private String callToolEndpoint(String toolName, Map<String, Object> input)
            throws IOException {

        String endpoint;
        String method = "GET";

        switch (toolName) {
            case "search_torrents":
                endpoint = String.format(
                        "%s%s/search?q=%s",
                        this.baseUrl,
                        API_TOOLS_PREFIX + "/torrents",
                        input.get("query")
                );
                break;

            case "get_torrent_details":
                endpoint = String.format(
                        "%s%s/%d",
                        this.baseUrl,
                        API_TOOLS_PREFIX + "/torrents",
                        ((Number) input.get("torrentId")).intValue()
                );
                break;

            case "check_torrent_safety":
                endpoint = String.format(
                        "%s%s/safety",
                        this.baseUrl,
                        API_TOOLS_PREFIX + "/torrents"
                );
                method = "POST";
                break;

            case "save_torrent":
                endpoint = String.format(
                        "%s%s/save",
                        this.baseUrl,
                        API_TOOLS_PREFIX + "/torrents"
                );
                method = "POST";
                break;

            default:
                throw new IllegalArgumentException("Unknown tool: " + toolName);
        }

        HttpURLConnection connection = null;
        try {
            URL url = new URL(endpoint);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod(method);
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setRequestProperty("Accept", "application/json");

            // Include session cookie if available
            // In production, this would use proper session management

            if ("POST".equals(method)) {
                connection.setDoOutput(true);

                Map<String, Object> body = new HashMap<>();
                if ("save_torrent".equals(toolName)) {
                    body.put("torrentId", input.get("torrentId"));
                } else if ("check_torrent_safety".equals(toolName)) {
                    body.put("torrentId", input.get("torrentId"));
                }

                try (OutputStream os = connection.getOutputStream()) {
                    byte[] inputBytes = mapper.writeValueAsString(body)
                            .getBytes(StandardCharsets.UTF_8);
                    os.write(inputBytes, 0, inputBytes.length);
                }
            }

            int responseCode = connection.getResponseCode();

            BufferedReader reader;
            if (responseCode >= 200 && responseCode < 300) {
                reader = new BufferedReader(
                        new InputStreamReader(
                                connection.getInputStream(),
                                StandardCharsets.UTF_8
                        )
                );
            } else {
                reader = new BufferedReader(
                        new InputStreamReader(
                                connection.getErrorStream(),
                                StandardCharsets.UTF_8
                        )
                );
            }

            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            reader.close();

            return response.toString();

        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /**
     * Generates a final response summarizing the actions taken.
     */
    private String generateFinalResponse(
            String userRequest,
            List<Map<String, Object>> actionResults) {

        String resultsSummary = actionResults.stream()
                .map(result -> String.format(
                        "- %s: %s",
                        result.get("tool"),
                        (Boolean) result.get("success") ? "Success" : "Failed"
                ))
                .reduce((a, b) -> a + "\n" + b)
                .orElse("No actions taken");

        String prompt = String.format(
                """
                User's original request: "%s"
                
                Actions taken:
                %s
                
                Summarize what was done to fulfill the user's request.
                Keep the response concise and focused on the results.
                """,
                userRequest,
                resultsSummary
        );

        return callGeminiApi(prompt);
    }

    /**
     * Calls the Gemini API.
     */
    private String callGeminiApi(String prompt) {
        String apiKey = ConfigLoader.getGeminiApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            System.err.println("Gemini API key not configured");
            return null;
        }

        String apiUrl = String.format(
                "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=%s",
                apiKey
        );

        HttpURLConnection connection = null;
        try {
            URL url = new URL(apiUrl);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setDoOutput(true);

            String requestBody = String.format(
                    "{\"contents\":[{\"parts\":[{\"text\":\"%s\"}]}]}",
                    escapeJson(prompt)
            );

            try (OutputStream os = connection.getOutputStream()) {
                byte[] input = requestBody.getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            int responseCode = connection.getResponseCode();

            if (responseCode == 200) {
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(
                                connection.getInputStream(),
                                StandardCharsets.UTF_8
                        )
                );

                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
                reader.close();

                // Parse JSON to extract text
                JsonNode jsonNode = mapper.readTree(response.toString());
                JsonNode candidates = jsonNode.path("candidates");

                if (candidates.isArray() && candidates.size() > 0) {
                    JsonNode content = candidates.get(0).path("content");
                    JsonNode parts = content.path("parts");

                    if (parts.isArray() && parts.size() > 0) {
                        return parts.get(0).path("text").asText();
                    }
                }

                return response.toString();

            } else {
                System.err.println("Gemini API error: " + responseCode);
                return null;
            }

        } catch (Exception e) {
            e.printStackTrace();
            return null;

        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /**
     * Escapes special characters for JSON.
     */
    private String escapeJson(String input) {
        if (input == null) {
            return "";
        }
        return input
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
