package ape.chamber.cli.mcp;

import ape.chamber.config.AgentConfig.McpEndpoint;
import ape.chamber.mcp.McpClientManager;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.ParentCommand;

import java.util.List;

@Command(name = "call", description = "Execute an MCP tool call", mixinStandardHelpOptions = true)
public class McpCallCommand implements Runnable {

    @ParentCommand
    private McpCommand parent;

    @Parameters(index = "0", description = "MCP endpoint (URL or command)")
    private String endpoint;

    @Parameters(index = "1", description = "Tool name to call")
    private String toolName;

    @Parameters(index = "2", description = "Tool arguments as JSON string")
    private String args;

    @Option(names = "--transport", description = "Transport type (stdio, streamable-http, sse)", defaultValue = "stdio")
    private String transport;

    @Override
    public void run() {
        McpClientManager manager = null;
        try {
            McpEndpoint mcpEndpoint = new McpEndpoint();
            if ("stdio".equals(transport)) {
                mcpEndpoint.setCommand(endpoint);
            } else {
                mcpEndpoint.setUrl(endpoint);
            }
            mcpEndpoint.setTransport(transport);

            manager = new McpClientManager(List.of(mcpEndpoint));
            manager.connect();
            manager.discoverTools();

            String result = manager.executeTool(toolName, args);
            System.out.println(result);
        } catch (Exception e) {
            System.err.println("Error calling MCP tool: " + e.getMessage());
        } finally {
            if (manager != null) {
                manager.close();
            }
        }
    }
}
