package ape.chamber.llm.anthropic;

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

public class AnthropicProvider implements LlmProvider {

    private static final Logger log = LoggerFactory.getLogger(AnthropicProvider.class);
    private static final ObjectMapper mapper = JsonUtil.mapper();
    private static final String API_URL = "https://api.anthropic.com/v1/messages";
    private static final String ANTHROPIC_VERSION = "2023-06-01";

    private final String apiKey;

    public AnthropicProvider(String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("API key must not be null or blank");
        }
        this.apiKey = apiKey;
    }

    @Override
    public LlmVendor vendor() {
        return LlmVendor.ANTHROPIC;
    }

    @Override
    public LlmResponse send(LlmRequest request) throws IOException, InterruptedException {
        ObjectNode body = buildRequestBody(request);
        String json = mapper.writeValueAsString(body);

        log.debug("Sending request to Anthropic API with model {}", request.model());

        HttpResponse<String> httpResponse = HttpUtil.post(API_URL, json, Map.of(
                "x-api-key", apiKey,
                "anthropic-version", ANTHROPIC_VERSION,
                "content-type", "application/json"
        ));

        if (httpResponse.statusCode() < 200 || httpResponse.statusCode() >= 300) {
            log.error("Anthropic API error (status {}): {}", httpResponse.statusCode(), httpResponse.body());
            throw new IOException("Anthropic API returned status " + httpResponse.statusCode() + ": " + httpResponse.body());
        }

        log.debug("Received response from Anthropic (status {})", httpResponse.statusCode());
        return parseResponse(httpResponse.body());
    }

    private ObjectNode buildRequestBody(LlmRequest request) {
        ObjectNode body = mapper.createObjectNode();
        body.put("model", request.model());
        body.put("max_tokens", request.maxTokens());
        body.put("temperature", request.temperature());

        // System prompt as top-level field
        if (request.systemPrompt() != null && !request.systemPrompt().isBlank()) {
            body.put("system", request.systemPrompt());
        }

        ArrayNode messages = body.putArray("messages");

        for (LlmMessage msg : request.messages()) {
            ObjectNode jsonMsg = messages.addObject();
            switch (msg.role()) {
                case USER -> {
                    jsonMsg.put("role", "user");
                    // Prepend name to content if present
                    String content = msg.content();
                    if (msg.name() != null && !msg.name().isBlank()) {
                        content = "**" + msg.name() + "**: " + content;
                    }
                    jsonMsg.put("content", content);
                }
                case ASSISTANT -> {
                    jsonMsg.put("role", "assistant");
                    if (msg.toolCalls() != null && !msg.toolCalls().isEmpty()) {
                        // Build content blocks array with text and tool_use
                        ArrayNode contentBlocks = jsonMsg.putArray("content");
                        if (msg.content() != null && !msg.content().isEmpty()) {
                            ObjectNode textBlock = contentBlocks.addObject();
                            textBlock.put("type", "text");
                            textBlock.put("text", msg.content());
                        }
                        for (ToolCall tc : msg.toolCalls()) {
                            ObjectNode toolUseBlock = contentBlocks.addObject();
                            toolUseBlock.put("type", "tool_use");
                            toolUseBlock.put("id", tc.id());
                            toolUseBlock.put("name", tc.name());
                            try {
                                toolUseBlock.set("input", mapper.readTree(tc.argumentsJson()));
                            } catch (Exception e) {
                                toolUseBlock.put("input", tc.argumentsJson());
                            }
                        }
                    } else {
                        jsonMsg.put("content", msg.content() != null ? msg.content() : "");
                    }
                }
                case TOOL -> {
                    jsonMsg.put("role", "user");
                    ArrayNode contentBlocks = jsonMsg.putArray("content");
                    ObjectNode resultBlock = contentBlocks.addObject();
                    resultBlock.put("type", "tool_result");
                    if (msg.toolCallId() != null) {
                        resultBlock.put("tool_use_id", msg.toolCallId());
                    }
                    resultBlock.put("content", msg.content());
                }
                case SYSTEM -> {
                    // Anthropic does not support system role in messages array;
                    // system prompt is handled at the top level. Skip or treat as user.
                    log.debug("Skipping SYSTEM message in Anthropic messages array (handled at top level)");
                }
            }
        }

        // Tools in Anthropic tool_use format
        if (request.availableTools() != null && !request.availableTools().isEmpty()) {
            ArrayNode tools = body.putArray("tools");
            for (JsonNode toolDef : request.availableTools()) {
                tools.add(convertToAnthropicTool(toolDef));
            }
        }

        return body;
    }

    private JsonNode convertToAnthropicTool(JsonNode toolDef) {
        // If the tool definition is already in Anthropic format (has "name" at top level), pass through
        if (toolDef.has("name") && toolDef.has("input_schema")) {
            return toolDef;
        }

        // Convert from OpenAI function format to Anthropic format
        // OpenAI: { "type": "function", "function": { "name": ..., "description": ..., "parameters": ... } }
        // Anthropic: { "name": ..., "description": ..., "input_schema": ... }
        JsonNode fn = toolDef.path("function");
        if (fn.isMissingNode()) {
            // Already a flat format or unknown; return as-is
            return toolDef;
        }

        ObjectNode anthropicTool = mapper.createObjectNode();
        anthropicTool.put("name", fn.path("name").asText());
        if (fn.has("description")) {
            anthropicTool.put("description", fn.path("description").asText());
        }
        if (fn.has("parameters")) {
            anthropicTool.set("input_schema", fn.get("parameters"));
        } else {
            ObjectNode emptySchema = mapper.createObjectNode();
            emptySchema.put("type", "object");
            emptySchema.putObject("properties");
            anthropicTool.set("input_schema", emptySchema);
        }
        return anthropicTool;
    }

    private LlmResponse parseResponse(String responseBody) throws IOException {
        JsonNode root = mapper.readTree(responseBody);

        String finishReason = root.path("stop_reason").asText(null);

        StringBuilder textContent = new StringBuilder();
        List<ToolCall> toolCalls = new ArrayList<>();

        JsonNode contentBlocks = root.path("content");
        if (contentBlocks.isArray()) {
            for (JsonNode block : contentBlocks) {
                String type = block.path("type").asText("");
                switch (type) {
                    case "text" -> {
                        if (textContent.length() > 0) {
                            textContent.append("\n");
                        }
                        textContent.append(block.path("text").asText(""));
                    }
                    case "tool_use" -> {
                        String id = block.path("id").asText();
                        String name = block.path("name").asText();
                        String arguments = mapper.writeValueAsString(block.get("input"));
                        toolCalls.add(new ToolCall(id, name, arguments));
                    }
                }
            }
        }

        // Parse usage
        LlmUsage usage = null;
        JsonNode usageNode = root.path("usage");
        if (!usageNode.isMissingNode()) {
            int inputTokens = usageNode.path("input_tokens").asInt(0);
            int outputTokens = usageNode.path("output_tokens").asInt(0);
            usage = new LlmUsage(inputTokens, outputTokens, inputTokens + outputTokens);
        }

        String content = textContent.isEmpty() ? null : textContent.toString();
        return new LlmResponse(content, toolCalls, finishReason, usage);
    }
}
