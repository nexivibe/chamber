package ape.chamber.cli.mcp;

import ape.chamber.cli.util.OutputFormatter;
import ape.chamber.config.AgentConfig.McpEndpoint;
import ape.chamber.mcp.McpClientManager;
import ape.chamber.mcp.McpToolDescriptor;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.ParentCommand;

import java.util.ArrayList;
import java.util.List;

@Command(name = "list-tools", description = "List available MCP tools from an endpoint", mixinStandardHelpOptions = true)
public class McpListToolsCommand implements Runnable {

    @ParentCommand
    private McpCommand parent;

    @Parameters(index = "0", description = "MCP endpoint (URL or command)")
    private String endpoint;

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

            List<McpToolDescriptor> tools = manager.discoverTools();

            if (tools.isEmpty()) {
                System.out.println("No tools discovered from endpoint: " + endpoint);
                return;
            }

            List<String[]> rows = new ArrayList<>();
            for (McpToolDescriptor tool : tools) {
                String desc = tool.description() != null ? tool.description() : "";
                if (desc.length() > 60) {
                    desc = desc.substring(0, 57) + "...";
                }
                rows.add(new String[]{tool.name(), desc});
            }

            OutputFormatter.printTable(rows, "TOOL", "DESCRIPTION");
        } catch (Exception e) {
            System.err.println("Error listing MCP tools: " + e.getMessage());
        } finally {
            if (manager != null) {
                manager.close();
            }
        }
    }
}
