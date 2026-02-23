package ape.chamber.llm;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

public record LlmRequest(
        String model,
        String systemPrompt,
        List<LlmMessage> messages,
        List<JsonNode> availableTools,
        double temperature,
        int maxTokens
) {
}
