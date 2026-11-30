package edu.nmt.web.utils;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.io.IOException;
import java.util.Map;

/**
 * Utility class for loading API configuration from JSON files.
 * Configuration is read from:
 * 1. Environment variables (highest priority)
 * 2. config/api_config.json file
 */
public class ConfigLoader {

    private static final String CONFIG_FILE_PATH = "config/api_config.json";
    private static Map<String, Object> cachedConfig;
    private static final ObjectMapper mapper = new ObjectMapper();

    /**
     * Gets the Gemini API key from environment variables or config file.
     */
    public static String getGeminiApiKey() {
        // Check environment variable first
        String envKey = System.getenv("GEMINI_API_KEY");
        if (envKey != null && !envKey.isBlank()) {
            return envKey;
        }

        // Check config file
        Map<String, Object> config = loadConfig();
        if (config != null && config.containsKey("gemini_api_key")) {
            Object value = config.get("gemini_api_key");
            if (value instanceof String && !((String) value).isBlank()) {
                return (String) value;
            }
        }

        return null;
    }

    /**
     * Gets the API base URL.
     */
    public static String getApiBaseUrl() {
        Map<String, Object> config = loadConfig();
        if (config != null && config.containsKey("api_base_url")) {
            Object value = config.get("api_base_url");
            if (value instanceof String) {
                return (String) value;
            }
        }

        return "http://localhost:8080";
    }

    /**
     * Gets the maximum number of agent steps.
     */
    public static int getMaxAgentSteps() {
        Map<String, Object> config = loadConfig();
        if (config != null && config.containsKey("agent")) {
            Object agentObj = config.get("agent");
            if (agentObj instanceof Map) {
                Object steps = ((Map<?, ?>) agentObj).get("max_steps");
                if (steps instanceof Number) {
                    return ((Number) steps).intValue();
                }
            }
        }

        return 10; // Default
    }

    /**
     * Loads the configuration file.
     */
    private static Map<String, Object> loadConfig() {
        if (cachedConfig != null) {
            return cachedConfig;
        }

        try {
            File configFile = new File(CONFIG_FILE_PATH);
            if (!configFile.exists()) {
                return null;
            }

            cachedConfig = mapper.readValue(configFile, Map.class);
            return cachedConfig;

        } catch (IOException exception) {
            exception.printStackTrace();
            return null;
        }
    }
}
