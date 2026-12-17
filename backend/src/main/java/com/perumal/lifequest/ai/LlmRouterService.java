package com.perumal.lifequest.ai;

import com.perumal.lifequest.config.AppProperties;
import com.perumal.lifequest.model.Enums;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Service
public class LlmRouterService {

    private static final Logger log = LoggerFactory.getLogger(LlmRouterService.class);

    private final AppProperties properties;
    private final RuleBasedAiProvider ruleBasedAiProvider;
    private final RestClient restClient;

    public LlmRouterService(AppProperties properties, RuleBasedAiProvider ruleBasedAiProvider) {
        this.properties = properties;
        this.ruleBasedAiProvider = ruleBasedAiProvider;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        int timeout = Math.max(3000, properties.getAi().getTimeoutMs());
        factory.setConnectTimeout(timeout);
        factory.setReadTimeout(timeout);
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    public AiProvider.AiResult generateResponse(String systemPrompt,
                                               String contextSummary,
                                               String userPrompt,
                                               Enums.AiLearningMode mode,
                                               boolean hintsOnly) {
        String provider = properties.getAi().getProvider() == null
                ? "rule-based" : properties.getAi().getProvider().trim().toLowerCase();
        String apiKey = properties.getAi().getApiKey();

        if (!provider.equals("rule-based") && apiKey != null && !apiKey.isBlank()) {
            try {
                if (provider.equals("gemini")) {
                    String text = callGemini(apiKey.trim(), systemPrompt + "\n\nPLAYER CONTEXT:\n" + contextSummary, userPrompt);
                    if (text != null && !text.isBlank()) {
                        return new AiProvider.AiResult(text, "gemini:" + properties.getAi().getModel(), false);
                    }
                } else if (provider.equals("openai-compatible")) {
                    String text = callOpenAiCompatible(apiKey.trim(), systemPrompt + "\n\nPLAYER CONTEXT:\n" + contextSummary, userPrompt);
                    if (text != null && !text.isBlank()) {
                        return new AiProvider.AiResult(text, "openai-compatible:" + properties.getAi().getModel(), false);
                    }
                }
            } catch (Exception ex) {
                log.warn("External AI provider '{}' unavailable ({}); falling back to RuleBasedAiProvider", provider, ex.getMessage());
            }
        }

        String fallback = ruleBasedAiProvider.respond(contextSummary, userPrompt, mode, hintsOnly);
        return new AiProvider.AiResult(fallback, "rule-based-fallback", true);
    }

    @SuppressWarnings("unchecked")
    private String callGemini(String apiKey, String systemInstruction, String userPrompt) {
        String model = properties.getAi().getModel() != null && !properties.getAi().getModel().isBlank()
                ? properties.getAi().getModel() : "gemini-2.0-flash";
        String url = (properties.getAi().getBaseUrl() != null && !properties.getAi().getBaseUrl().isBlank())
                ? properties.getAi().getBaseUrl()
                : "https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent?key=" + apiKey;

        Map<String, Object> body = Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", systemInstruction))),
                "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", userPrompt))))
        );

        Map<String, Object> response = restClient.post()
                .uri(url)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);

        if (response == null) return null;
        List<Map<String, Object>> candidates = (List<Map<String, Object>>) response.get("candidates");
        if (candidates == null || candidates.isEmpty()) return null;
        Map<String, Object> content = (Map<String, Object>) candidates.get(0).get("content");
        if (content == null) return null;
        List<Map<String, Object>> parts = (List<Map<String, Object>>) content.get("parts");
        if (parts == null || parts.isEmpty()) return null;
        return String.valueOf(parts.get(0).get("text"));
    }

    @SuppressWarnings("unchecked")
    private String callOpenAiCompatible(String apiKey, String systemInstruction, String userPrompt) {
        String baseUrl = (properties.getAi().getBaseUrl() != null && !properties.getAi().getBaseUrl().isBlank())
                ? properties.getAi().getBaseUrl()
                : "https://api.openai.com/v1/chat/completions";
        String model = properties.getAi().getModel() != null && !properties.getAi().getModel().isBlank()
                ? properties.getAi().getModel() : "gpt-4o-mini";

        Map<String, Object> body = Map.of(
                "model", model,
                "messages", List.of(
                        Map.of("role", "system", "content", systemInstruction),
                        Map.of("role", "user", "content", userPrompt)
                ),
                "temperature", 0.4
        );

        Map<String, Object> response = restClient.post()
                .uri(baseUrl)
                .header("Authorization", "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);

        if (response == null) return null;
        List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");
        if (choices == null || choices.isEmpty()) return null;
        Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
        if (message == null) return null;
        return String.valueOf(message.get("content"));
    }
}
