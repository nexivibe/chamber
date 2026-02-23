package ape.chamber.agent;

import ape.chamber.config.AgentConfig;
import ape.chamber.conversation.ConversationMessage;
import ape.chamber.conversation.ConversationSnapshot;
import ape.chamber.llm.LlmMessage;
import ape.chamber.llm.LlmRequest;
import ape.chamber.llm.LlmRole;
import ape.chamber.mcp.McpClientManager;
import ape.chamber.mcp.McpToolDescriptor;
import ape.chamber.memory.Fact;
import ape.chamber.memory.FactQuery;
import ape.chamber.memory.FactResult;
import ape.chamber.memory.MemoryStore;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Builds LLM prompts from conversation state, personality, memory, and available tools.
 */
public class AgentResponseComposer {

    private static final Logger log = LoggerFactory.getLogger(AgentResponseComposer.class);

    public LlmRequest compose(AgentContext context, ConversationSnapshot snapshot) {
        AgentConfig config = context.config();

        String systemPrompt = buildSystemPrompt(context, snapshot);
        List<LlmMessage> messages = buildMessages(snapshot, config);
        List<JsonNode> toolDefs = buildToolDefinitions(context);

        return new LlmRequest(
                config.getModel(),
                systemPrompt,
                messages,
                toolDefs,
                0.7,
                4096
        );
    }

    private String buildSystemPrompt(AgentContext context, ConversationSnapshot snapshot) {
        AgentConfig config = context.config();
        StringBuilder sb = new StringBuilder();

        // Core personality
        sb.append(config.getPersonality());

        // Memory context
        if (config.getMemory().isEnabled() && context.memoryStore() != null) {
            String memoryContext = buildMemoryContext(context, snapshot);
            if (!memoryContext.isEmpty()) {
                sb.append("\n\n## Relevant memories\n").append(memoryContext);
            }
        }

        // Tool instructions
        if (context.mcpClientManager() != null || config.getWebSearch().isEnabled()) {
            sb.append("\n\n## Available capabilities\n");
            if (config.getWebSearch().isEnabled()) {
                sb.append("- You can search the web for current information.\n");
            }
            if (config.getHttpActions().isEnabled()) {
                sb.append("- You can make HTTP requests to allowed hosts.\n");
            }
        }

        sb.append("\n\nYou are participating in a conversation. Your name is: ").append(config.getName());
        sb.append("\nRespond naturally and in character. Be concise unless detail is warranted.");

        return sb.toString();
    }

    private String buildMemoryContext(AgentContext context, ConversationSnapshot snapshot) {
        try {
            // Use the last few messages as query context
            List<ConversationMessage> msgs = snapshot.messages();
            String queryText = msgs.stream()
                    .skip(Math.max(0, msgs.size() - 3))
                    .map(ConversationMessage::content)
                    .collect(Collectors.joining(" "));

            if (queryText.isBlank()) return "";

            int maxFacts = context.config().getMemory().getMaxFactsInContext();
            List<FactResult> results = context.memoryStore().search(FactQuery.text(queryText, maxFacts));

            if (results.isEmpty()) return "";

            StringBuilder sb = new StringBuilder();
            for (FactResult r : results) {
                sb.append("- ").append(r.fact().getContent()).append("\n");
            }
            return sb.toString();
        } catch (IOException e) {
            log.warn("Failed to query memory for context: {}", e.getMessage());
            return "";
        }
    }

    private List<LlmMessage> buildMessages(ConversationSnapshot snapshot, AgentConfig config) {
        List<LlmMessage> messages = new ArrayList<>();
        for (ConversationMessage msg : snapshot.messages()) {
            LlmRole role;
            if (msg.name() != null && msg.name().equals(config.getName())) {
                role = LlmRole.ASSISTANT;
            } else {
                role = LlmRole.USER;
            }
            messages.add(new LlmMessage(role, msg.content(), msg.name(), null, null));
        }
        return messages;
    }

    private List<JsonNode> buildToolDefinitions(AgentContext context) {
        List<JsonNode> tools = new ArrayList<>();

        // MCP tools
        if (context.mcpClientManager() != null) {
            try {
                List<McpToolDescriptor> mcpTools = context.mcpClientManager().discoverTools();
                for (McpToolDescriptor tool : mcpTools) {
                    tools.add(tool.toToolDefinition());
                }
            } catch (Exception e) {
                log.warn("Failed to discover MCP tools: {}", e.getMessage());
            }
        }

        return tools.isEmpty() ? Collections.emptyList() : tools;
    }
}
