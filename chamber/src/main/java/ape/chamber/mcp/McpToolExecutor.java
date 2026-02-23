package ape.chamber.mcp;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ape.chamber.util.JsonUtil;

import java.util.Map;

/**
 * Wraps an MCP client to execute individual tool calls and extract text results.
 */
public class McpToolExecutor {

    private static final Logger log = LoggerFactory.getLogger(McpToolExecutor.class);

    private final McpSyncClient client;

    public McpToolExecutor(McpSyncClient client) {
        this.client = client;
    }

    /**
     * Executes a tool call on the wrapped MCP client.
     *
     * @param toolName      the name of the tool to invoke
     * @param argumentsJson JSON string of tool arguments
     * @return the text content extracted from the tool result
     * @throws Exception if the call fails
     */
    @SuppressWarnings("unchecked")
    public String execute(String toolName, String argumentsJson) throws Exception {
        log.debug("Executing MCP tool '{}' with arguments: {}", toolName, argumentsJson);

        Map<String, Object> arguments = JsonUtil.fromJson(argumentsJson, Map.class);

        CallToolRequest request = new CallToolRequest(toolName, arguments);
        CallToolResult result = client.callTool(request);

        StringBuilder sb = new StringBuilder();
        for (var content : result.content()) {
            if (content instanceof io.modelcontextprotocol.spec.McpSchema.TextContent textContent) {
                if (!sb.isEmpty()) {
                    sb.append("\n");
                }
                sb.append(textContent.text());
            }
        }

        String text = sb.toString();
        log.debug("MCP tool '{}' returned {} characters", toolName, text.length());
        return text;
    }
}
