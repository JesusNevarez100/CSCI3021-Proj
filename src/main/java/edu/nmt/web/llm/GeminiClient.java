package edu.nmt.web.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.nmt.web.utils.ConfigLoader;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Client for interacting with Google Gemini API.
 * Uses the free tier API endpoint.
 */
public class GeminiClient {

    private static final String API_URL_FORMAT =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=%s";

    private final ObjectMapper mapper;

    public GeminiClient() {
        this.mapper = new ObjectMapper();
    }

    /**
     * Generates content using Gemini API.
     *
     * @param prompt The prompt to send to Gemini
     * @return The generated response text, or null if an error occurred
     */
    public String generateContent(String prompt) {
        String apiKey = ConfigLoader.getGeminiApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            System.err.println("Gemini API key not configured");
            return null;
        }

        HttpURLConnection connection = null;
        try {
            URL url = new URL(String.format(API_URL_FORMAT, apiKey));
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setDoOutput(true);

            // Create the request body
            String requestBody = String.format(
                    "{\"contents\":[{\"parts\":[{\"text\":\"%s\"}]}]}",
                    escapeJson(prompt)
            );

            // Send request
            try (OutputStream os = connection.getOutputStream()) {
                byte[] input = requestBody.getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            // Read response
            int responseCode = connection.getResponseCode();

            if (responseCode == HttpURLConnection.HTTP_OK) {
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

                // Parse JSON response
                JsonNode jsonNode = mapper.readTree(response.toString());
                JsonNode candidates = jsonNode.path("candidates");

                if (candidates.isArray() && candidates.size() > 0) {
                    JsonNode content = candidates.get(0).path("content");
                    JsonNode parts = content.path("parts");

                    if (parts.isArray() && parts.size() > 0) {
                        return parts.get(0).path("text").asText();
                    }
                }

                return null;

            } else {
                System.err.println(
                        "Gemini API error: " + responseCode
                );
                // Try to read error stream for more details
                try (BufferedReader errorReader = new BufferedReader(
                        new InputStreamReader(connection.getErrorStream(), StandardCharsets.UTF_8))) {
                    StringBuilder errorResponse = new StringBuilder();
                    String line;
                    while ((line = errorReader.readLine()) != null) {
                        errorResponse.append(line);
                    }
                    if (errorResponse.length() > 0) {
                        System.err.println("Error response: " + errorResponse.toString());
                    }
                } catch (Exception e) {
                    // Ignore error reading error stream
                }
                return null;
            }

        } catch (Exception exception) {
            exception.printStackTrace();
            return null;

        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /**
     * Generates content for planning (agent reasoning).
     */
    public String generatePlanningResponse(
            String userRequest,
            String availableTools,
            String observations) {

        String prompt = String.format(
                """
                You are an AI agent that helps users search for and manage torrents.
                Available tools: %s
                
                User's request: %s
                
                Observations from previous actions: %s
                
                Provide a step-by-step plan of actions to accomplish the user's request.
                Format your response as a JSON array of tool calls with the following structure:
                [
                  {
                    "tool": "tool_name",
                    "input": { "parameter": "value" }
                  }
                ]
                
                Only use the available tools. Be specific with parameters.
                """,
                availableTools,
                userRequest,
                observations != null ? observations : "No previous observations"
        );

        return generateContent(prompt);
    }

    /**
     * Escapes special characters in a string for JSON.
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
