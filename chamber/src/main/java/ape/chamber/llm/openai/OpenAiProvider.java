package ape.chamber.llm.openai;

import ape.chamber.llm.*;
import ape.chamber.util.HttpUtil;
import ape.chamber.util.JsonUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class OpenAiProvider implements LlmProvider {

    private static final Logger log = LoggerFactory.getLogger(OpenAiProvider.class);
    private static final ObjectMapper mapper = JsonUtil.mapper();

    private final String apiKey;
    private final String baseUrl;

    public OpenAiProvider(String apiKey) {
        this(apiKey, "https://api.openai.com");
    }

    public OpenAiProvider(String apiKey, String baseUrl) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("API key must not be null or blank");
        }
        this.apiKey = apiKey;
        this.baseUrl = baseUrl != null ? baseUrl.replaceAll("/+$", "") : "https://api.openai.com";
    }

    @Override
    public LlmVendor vendor() {
        return LlmVendor.OPENAI;
    }

    @Override
    public LlmResponse send(LlmRequest request) throws IOException, InterruptedException {
        ObjectNode body = buildRequestBody(request);
        String url = baseUrl + "/v1/chat/completions";
        String json = mapper.writeValueAsString(body);

        log.debug("Sending request to {} with model {}", url, request.model());

        HttpResponse<String> httpResponse = HttpUtil.post(url, json, Map.of(
                "Authorization", "Bearer " + apiKey,
                "Content-Type", "application/json"
        ));

        if (httpResponse.statusCode() < 200 || httpResponse.statusCode() >= 300) {
            log.error("OpenAI API error (status {}): {}", httpResponse.statusCode(), httpResponse.body());
            throw new IOException("OpenAI API returned status " + httpResponse.statusCode() + ": " + httpResponse.body());
        }

        log.debug("Received response from OpenAI (status {})", httpResponse.statusCode());
        return parseResponse(httpResponse.body());
    }

    ObjectNode buildRequestBody(LlmRequest request) {
        ObjectNode body = mapper.createObjectNode();
        body.put("model", request.model());
        body.put("temperature", request.temperature());
        body.put("max_tokens", request.maxTokens());

        ArrayNode messages = body.putArray("messages");

        // System prompt as first system message
        if (request.systemPrompt() != null && !request.systemPrompt().isBlank()) {
            ObjectNode systemMsg = messages.addObject();
            systemMsg.put("role", "system");
            systemMsg.put("content", request.systemPrompt());
        }

        // Conversation messages
        for (LlmMessage msg : request.messages()) {
            ObjectNode jsonMsg = messages.addObject();
            switch (msg.role()) {
                case SYSTEM -> {
                    jsonMsg.put("role", "system");
                    jsonMsg.put("content", msg.content());
                }
                case USER -> {
                    jsonMsg.put("role", "user");
                    jsonMsg.put("content", msg.content());
                    if (msg.name() != null && !msg.name().isBlank()) {
                        jsonMsg.put("name", msg.name());
                    }
                }
                case ASSISTANT -> {
                    jsonMsg.put("role", "assistant");
                    if (msg.content() != null) {
                        jsonMsg.put("content", msg.content());
                    }
                    if (msg.toolCalls() != null && !msg.toolCalls().isEmpty()) {
                        ArrayNode toolCallsArray = jsonMsg.putArray("tool_calls");
                        for (ToolCall tc : msg.toolCalls()) {
                            ObjectNode tcNode = toolCallsArray.addObject();
                            tcNode.put("id", tc.id());
                            tcNode.put("type", "function");
                            ObjectNode fnNode = tcNode.putObject("function");
                            fnNode.put("name", tc.name());
                            fnNode.put("arguments", tc.argumentsJson());
                        }
                    }
                }
                case TOOL -> {
                    jsonMsg.put("role", "tool");
                    jsonMsg.put("content", msg.content());
                    if (msg.toolCallId() != null) {
                        jsonMsg.put("tool_call_id", msg.toolCallId());
                    }
                }
            }
        }

        // Tools as functions array
        if (request.availableTools() != null && !request.availableTools().isEmpty()) {
            ArrayNode tools = body.putArray("tools");
            for (JsonNode toolDef : request.availableTools()) {
                tools.add(toolDef);
            }
        }

        return body;
    }

    LlmResponse parseResponse(String responseBody) throws IOException {
        JsonNode root = mapper.readTree(responseBody);

        JsonNode choices = root.path("choices");
        if (!choices.isArray() || choices.isEmpty()) {
            throw new IOException("OpenAI response contained no choices");
        }

        JsonNode firstChoice = choices.get(0);
        String finishReason = firstChoice.path("finish_reason").asText(null);

        JsonNode message = firstChoice.path("message");
        String content = message.path("content").isNull() ? null : message.path("content").asText(null);

        // Parse tool calls
        List<ToolCall> toolCalls = new ArrayList<>();
        JsonNode toolCallsNode = message.path("tool_calls");
        if (toolCallsNode.isArray()) {
            for (JsonNode tcNode : toolCallsNode) {
                String id = tcNode.path("id").asText();
                JsonNode fn = tcNode.path("function");
                String name = fn.path("name").asText();
                String arguments = fn.path("arguments").asText();
                toolCalls.add(new ToolCall(id, name, arguments));
            }
        }

        // Parse usage
        LlmUsage usage = null;
        JsonNode usageNode = root.path("usage");
        if (!usageNode.isMissingNode()) {
            int promptTokens = usageNode.path("prompt_tokens").asInt(0);
            int completionTokens = usageNode.path("completion_tokens").asInt(0);
            int totalTokens = usageNode.path("total_tokens").asInt(0);
            usage = new LlmUsage(promptTokens, completionTokens, totalTokens);
        }

        return new LlmResponse(content, toolCalls, finishReason, usage);
    }
}
