package ape.chamber.mcp;

import ape.chamber.config.AgentConfig.McpEndpoint;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientSseClientTransport;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.client.transport.ServerParameters;
import io.modelcontextprotocol.client.transport.StdioClientTransport;
import io.modelcontextprotocol.json.jackson.JacksonMcpJsonMapper;
import io.modelcontextprotocol.spec.McpSchema;
import io.modelcontextprotocol.spec.McpSchema.Tool;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ape.chamber.util.JsonUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Manages multiple MCP client connections, discovers tools from all endpoints,
 * and routes tool execution requests to the correct client.
 */
public class McpClientManager {

    private static final Logger log = LoggerFactory.getLogger(McpClientManager.class);

    private final List<McpEndpoint> endpoints;
    private final List<McpSyncClient> clients = new ArrayList<>();
    private final Map<String, McpSyncClient> clientsByToolName = new HashMap<>();

    public McpClientManager(List<McpEndpoint> endpoints) {
        this.endpoints = endpoints;
    }

    public void connect() {
        for (McpEndpoint endpoint : endpoints) {
            String transport = endpoint.getTransport();
            log.info("Connecting to MCP endpoint: transport={}, url={}, command={}",
                    transport, endpoint.getUrl(), endpoint.getCommand());

            try {
                McpSyncClient client = createClient(endpoint);
                client.initialize();
                clients.add(client);
                log.info("Successfully connected to MCP endpoint: {}", endpointLabel(endpoint));
            } catch (Exception e) {
                log.error("Failed to connect to MCP endpoint: {}", endpointLabel(endpoint), e);
            }
        }
    }

    public List<McpToolDescriptor> discoverTools() {
        List<McpToolDescriptor> tools = new ArrayList<>();

        for (McpSyncClient client : clients) {
            try {
                McpSchema.ListToolsResult result = client.listTools();
                for (Tool tool : result.tools()) {
                    String inputSchemaJson = JsonUtil.toJson(tool.inputSchema());
                    McpToolDescriptor descriptor = new McpToolDescriptor(
                            tool.name(),
                            tool.description(),
                            JsonUtil.readTree(inputSchemaJson)
                    );
                    tools.add(descriptor);
                    clientsByToolName.put(tool.name(), client);
                    log.debug("Discovered MCP tool: {}", tool.name());
                }
            } catch (Exception e) {
                log.error("Failed to discover tools from MCP client", e);
            }
        }

        log.info("Discovered {} MCP tools across {} clients", tools.size(), clients.size());
        return tools;
    }

    public String executeTool(String toolName, String argumentsJson) throws Exception {
        McpSyncClient client = clientsByToolName.get(toolName);
        if (client == null) {
            throw new IllegalArgumentException("Unknown MCP tool: " + toolName);
        }

        McpToolExecutor executor = new McpToolExecutor(client);
        return executor.execute(toolName, argumentsJson);
    }

    public void close() {
        for (McpSyncClient client : clients) {
            try {
                client.close();
            } catch (Exception e) {
                log.warn("Error closing MCP client", e);
            }
        }
        clients.clear();
        clientsByToolName.clear();
        log.info("All MCP connections closed");
    }

    private McpSyncClient createClient(McpEndpoint endpoint) {
        String transport = endpoint.getTransport();

        if ("stdio".equals(transport)) {
            ServerParameters serverParams = ServerParameters.builder(endpoint.getCommand())
                    .args(endpoint.getArgs() != null ? endpoint.getArgs() : List.of())
                    .build();
            StdioClientTransport stdioTransport = new StdioClientTransport(serverParams, new JacksonMcpJsonMapper(new com.fasterxml.jackson.databind.ObjectMapper()));
            return McpClient.sync(stdioTransport).build();
        } else if ("streamable-http".equals(transport)) {
            HttpClientStreamableHttpTransport httpTransport =
                    HttpClientStreamableHttpTransport.builder(endpoint.getUrl()).build();
            return McpClient.sync(httpTransport).build();
        } else if ("sse".equals(transport)) {
            HttpClientSseClientTransport sseTransport =
                    HttpClientSseClientTransport.builder(endpoint.getUrl()).build();
            return McpClient.sync(sseTransport).build();
        } else {
            throw new IllegalArgumentException("Unsupported MCP transport: " + transport);
        }
    }

    private String endpointLabel(McpEndpoint endpoint) {
        if (endpoint.getUrl() != null) {
            return endpoint.getUrl();
        }
        return endpoint.getCommand();
    }
}
