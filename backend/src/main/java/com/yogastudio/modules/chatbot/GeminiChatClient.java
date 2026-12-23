package com.yogastudio.modules.chatbot;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yogastudio.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public interface GeminiChatClient {
    boolean isConfigured();
    Optional<String> generateReply(String systemInstruction, String conversationPrompt);
}

@Component
class DefaultGeminiChatClient implements GeminiChatClient {

    private static final Logger log = LoggerFactory.getLogger(DefaultGeminiChatClient.class);

    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    DefaultGeminiChatClient(AppProperties appProperties, ObjectMapper objectMapper) {
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(Math.max(3, appProperties.getChatbot().getTimeoutSeconds())))
                .build();
    }

    @Override
    public boolean isConfigured() {
        String key = appProperties.getChatbot().getGeminiApiKey();
        return appProperties.getChatbot().isEnabled() && key != null && !key.isBlank();
    }

    @Override
    public Optional<String> generateReply(String systemInstruction, String conversationPrompt) {
        if (!isConfigured()) {
            return Optional.empty();
        }
        try {
            AppProperties.Chatbot cfg = appProperties.getChatbot();
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("model", cfg.getGeminiModel());
            payload.put("system_instruction", systemInstruction);
            payload.put("input", conversationPrompt);
            payload.put("store", false);

            String bodyJson = objectMapper.writeValueAsString(payload);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(cfg.getGeminiApiUrl()))
                    .timeout(Duration.ofSeconds(Math.max(4, cfg.getTimeoutSeconds())))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", cfg.getGeminiApiKey().trim())
                    .POST(HttpRequest.BodyPublishers.ofString(bodyJson))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.warn("Gemini API returned HTTP {} — falling back to DB Knowledge Engine", response.statusCode());
                return Optional.empty();
            }

            JsonNode root = objectMapper.readTree(response.body());
            String text = extractTextFromInteractionResponse(root);
            if (text == null || text.isBlank()) {
                log.warn("Gemini API returned empty text — falling back to DB Knowledge Engine");
                return Optional.empty();
            }
            return Optional.of(text.trim());
        } catch (Exception ex) {
            log.warn("Gemini API call failed ({}) — falling back to DB Knowledge Engine", ex.getMessage());
            return Optional.empty();
        }
    }

    private String extractTextFromInteractionResponse(JsonNode root) {
        if (root == null) return null;

        // Interactions API v1 steps schema
        JsonNode steps = root.path("steps");
        if (steps.isArray()) {
            StringBuilder lastModelText = new StringBuilder();
            for (JsonNode step : steps) {
                if ("model_output".equalsIgnoreCase(step.path("type").asText())) {
                    StringBuilder chunk = new StringBuilder();
                    JsonNode contentArr = step.path("content");
                    if (contentArr.isArray()) {
                        for (JsonNode item : contentArr) {
                            if ("text".equalsIgnoreCase(item.path("type").asText()) && item.has("text")) {
                                chunk.append(item.path("text").asText());
                            }
                        }
                    }
                    if (!chunk.isEmpty()) {
                        lastModelText = chunk;
                    }
                }
            }
            if (!lastModelText.isEmpty()) {
                return lastModelText.toString();
            }
        }

        // Defensive fallback for outputs[] or candidates[]
        JsonNode outputs = root.path("outputs");
        if (outputs.isArray()) {
            StringBuilder sb = new StringBuilder();
            for (JsonNode out : outputs) {
                if (out.has("text")) {
                    sb.append(out.path("text").asText());
                }
            }
            if (!sb.isEmpty()) return sb.toString();
        }

        JsonNode candidates = root.path("candidates");
        if (candidates.isArray() && !candidates.isEmpty()) {
            JsonNode parts = candidates.get(0).path("content").path("parts");
            if (parts.isArray()) {
                StringBuilder sb = new StringBuilder();
                for (JsonNode part : parts) {
                    if (part.has("text")) {
                        sb.append(part.path("text").asText());
                    }
                }
                if (!sb.isEmpty()) return sb.toString();
            }
        }
        return null;
    }
}
