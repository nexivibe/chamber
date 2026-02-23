package ape.chamber.agent;

import ape.chamber.config.AgentConfig;
import ape.chamber.conversation.ConversationSnapshot;
import ape.chamber.conversation.PollResult;
import ape.chamber.llm.*;
import ape.chamber.memory.Fact;
import ape.chamber.util.JsonUtil;
import ape.chamber.util.RetryUtil;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Main heartbeat/poll/respond cycle for an agent. Designed to run on a virtual thread.
 */
public class AgentLoop implements Runnable {

    private static final Logger log = LoggerFactory.getLogger(AgentLoop.class);
    private static final int MAX_TOOL_ROUNDS = 5;

    private final AgentContext context;
    private final AgentResponseComposer composer;
    private final AtomicBoolean running = new AtomicBoolean(true);
    private volatile boolean singleShot = false;

    public AgentLoop(AgentContext context) {
        this.context = context;
        this.composer = new AgentResponseComposer();
    }

    public void setSingleShot(boolean singleShot) {
        this.singleShot = singleShot;
    }

    public void stop() {
        running.set(false);
    }

    public boolean isRunning() {
        return running.get();
    }

    @Override
    public void run() {
        AgentConfig config = context.config();
        log.info("Agent '{}' ({}) starting heartbeat loop", config.getName(), config.getId());

        // Connect MCP clients if configured
        if (context.mcpClientManager() != null) {
            try {
                context.mcpClientManager().connect();
                log.info("MCP clients connected for agent '{}'", config.getId());
            } catch (Exception e) {
                log.warn("Failed to connect MCP clients: {}", e.getMessage());
            }
        }

        try {
            while (running.get()) {
                try {
                    List<String> urls = resolvePollUrls();
                    for (String url : urls) {
                        if (!running.get()) break;
                        processSingleUrl(url);
                    }
                } catch (Exception e) {
                    log.error("Error in agent loop cycle: {}", e.getMessage(), e);
                }

                if (singleShot) {
                    running.set(false);
                    break;
                }

                try {
                    Thread.sleep(config.getHeartbeatIntervalSeconds() * 1000L);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        } finally {
            shutdown();
        }

        log.info("Agent '{}' ({}) stopped", config.getName(), config.getId());
    }

    private List<String> resolvePollUrls() {
        AgentConfig config = context.config();
        List<String> urls = new ArrayList<>();

        // Discover from topic listing if configured
        if (config.getTopicListingUrl() != null && !config.getTopicListingUrl().isBlank()) {
            try {
                List<String> discovered = context.topicListingPoller().discoverUrls(config.getTopicListingUrl());
                urls.addAll(discovered);
            } catch (Exception e) {
                log.warn("Failed to discover topics from {}: {}", config.getTopicListingUrl(), e.getMessage());
            }
        }

        // Add direct poll URLs
        if (config.getPollUrls() != null) {
            urls.addAll(config.getPollUrls());
        }

        return urls;
    }

    private void processSingleUrl(String url) {
        try {
            AgentConfig config = context.config();
            ConversationSnapshot snapshot = context.conversationPoller().poll(url, config.getId());
            PollResult result = context.engagementGuard().evaluate(url, snapshot);

            if (!result.shouldRespond()) {
                log.debug("Skipping {} - {}", url, result.reason());
                // Still record the hash so we detect future changes
                context.engagementGuard().recordHash(url, snapshot.contentHash());
                return;
            }

            log.info("Responding to conversation at {}", url);

            // Build LLM request
            LlmRequest request = composer.compose(context, snapshot);

            // Multi-turn tool use loop
            String finalContent = executeWithToolLoop(request);

            if (finalContent != null && !finalContent.isBlank()) {
                // Post response back
                postResponse(url, config, finalContent);

                // Record engagement
                context.engagementGuard().recordResponse(url);

                // Auto-observe facts
                if (config.getMemory().isEnabled() && config.getMemory().isAutoObserve() && context.memoryStore() != null) {
                    autoObserveFacts(snapshot, finalContent);
                }
            }

        } catch (Exception e) {
            log.error("Error processing URL {}: {}", url, e.getMessage(), e);
        }
    }

    private String executeWithToolLoop(LlmRequest request) throws Exception {
        LlmRequest current = request;

        for (int round = 0; round < MAX_TOOL_ROUNDS; round++) {
            final LlmRequest req = current;
            LlmResponse response = RetryUtil.withRetry(
                    "LLM call", 3, 1000,
                    () -> context.llmProvider().send(req));

            if (!response.hasToolCalls()) {
                return response.content();
            }

            // Execute tool calls
            List<LlmMessage> updatedMessages = new ArrayList<>(current.messages());
            updatedMessages.add(LlmMessage.assistant(response.content(), response.toolCalls()));

            for (ToolCall toolCall : response.toolCalls()) {
                String toolResult = executeToolCall(toolCall);
                updatedMessages.add(LlmMessage.toolResult(toolCall.id(), toolResult));
            }

            current = new LlmRequest(
                    current.model(),
                    current.systemPrompt(),
                    updatedMessages,
                    current.availableTools(),
                    current.temperature(),
                    current.maxTokens()
            );
        }

        // Force final response without tools after max rounds
        LlmRequest finalRequest = new LlmRequest(
                current.model(),
                current.systemPrompt(),
                current.messages(),
                List.of(), // no tools
                current.temperature(),
                current.maxTokens()
        );
        LlmResponse finalResponse = context.llmProvider().send(finalRequest);
        return finalResponse.content();
    }

    private String executeToolCall(ToolCall toolCall) {
        try {
            if (context.mcpClientManager() != null) {
                return context.mcpClientManager().executeTool(toolCall.name(), toolCall.argumentsJson());
            }
            return "Error: No tool executor available for: " + toolCall.name();
        } catch (Exception e) {
            log.error("Tool execution failed for {}: {}", toolCall.name(), e.getMessage());
            return "Error executing tool: " + e.getMessage();
        }
    }

    private void postResponse(String conversationUrl, AgentConfig config, String content) {
        try {
            var payload = Map.of(
                    "name", config.getName(),
                    "agentId", config.getId(),
                    "content", content
            );
            String json = JsonUtil.toJson(payload);
            HttpResponse<String> resp = ape.chamber.util.HttpUtil.post(
                    conversationUrl,
                    json,
                    Map.of("Content-Type", "application/json")
            );
            if (resp.statusCode() >= 400) {
                log.warn("Failed to post response to {}: HTTP {}", conversationUrl, resp.statusCode());
            }
        } catch (Exception e) {
            log.error("Failed to post response to {}: {}", conversationUrl, e.getMessage());
        }
    }

    private void autoObserveFacts(ConversationSnapshot snapshot, String response) {
        try {
            String recentContent = buildRecentExchangeSummary(snapshot, response);
            LlmRequest extractRequest = new LlmRequest(
                    context.config().getModel(),
                    "Extract 0-3 key facts worth remembering from the following exchange. " +
                            "Return as a JSON array of objects with 'content' (string) and 'tags' (array of strings). " +
                            "Only include genuinely novel and useful facts. Return an empty array [] if nothing is worth remembering.",
                    List.of(LlmMessage.user(null, recentContent)),
                    List.of(),
                    0.3,
                    1024
            );

            LlmResponse extractResponse = context.llmProvider().send(extractRequest);
            if (extractResponse.content() != null) {
                parseFacts(extractResponse.content(), snapshot.conversationId());
            }
        } catch (Exception e) {
            log.debug("Auto-observe failed: {}", e.getMessage());
        }
    }

    private String buildRecentExchangeSummary(ConversationSnapshot snapshot, String response) {
        List<ape.chamber.conversation.ConversationMessage> msgs = snapshot.messages();
        StringBuilder sb = new StringBuilder();
        int start = Math.max(0, msgs.size() - 5);
        for (int i = start; i < msgs.size(); i++) {
            var msg = msgs.get(i);
            sb.append(msg.name()).append(": ").append(msg.content()).append("\n");
        }
        sb.append(context.config().getName()).append(": ").append(response);
        return sb.toString();
    }

    private void parseFacts(String llmOutput, String conversationId) {
        try {
            // Strip markdown code fences if present
            String cleaned = llmOutput.strip();
            if (cleaned.startsWith("```")) {
                cleaned = cleaned.replaceAll("^```[a-z]*\\n?", "").replaceAll("\\n?```$", "");
            }

            JsonNode array = JsonUtil.readTree(cleaned);
            if (array.isArray()) {
                for (JsonNode node : array) {
                    String content = node.has("content") ? node.get("content").asText() : null;
                    if (content == null || content.isBlank()) continue;

                    List<String> tags = new ArrayList<>();
                    if (node.has("tags") && node.get("tags").isArray()) {
                        for (JsonNode tag : node.get("tags")) {
                            tags.add(tag.asText());
                        }
                    }

                    Fact fact = Fact.create(context.config().getId(), content, tags, "conversation:" + conversationId);
                    context.memoryStore().store(fact);
                    log.debug("Auto-observed fact: {}", content);
                }
            }
        } catch (Exception e) {
            log.debug("Failed to parse auto-observed facts: {}", e.getMessage());
        }
    }

    private void shutdown() {
        try {
            if (context.memoryStore() != null) {
                context.memoryStore().close();
            }
        } catch (Exception e) {
            log.warn("Error closing memory store: {}", e.getMessage());
        }

        try {
            if (context.mcpClientManager() != null) {
                context.mcpClientManager().close();
            }
        } catch (Exception e) {
            log.warn("Error closing MCP clients: {}", e.getMessage());
        }
    }
}
