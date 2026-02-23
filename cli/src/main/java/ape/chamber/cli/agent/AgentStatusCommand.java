package ape.chamber.cli.agent;

import ape.chamber.config.AgentConfig;
import ape.chamber.config.AgentConfigLoader;
import ape.chamber.config.ChamberHome;
import picocli.CommandLine.Command;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.ParentCommand;

import java.util.Optional;

@Command(name = "status", description = "Show agent configuration summary", mixinStandardHelpOptions = true)
public class AgentStatusCommand implements Runnable {

    @ParentCommand
    private AgentCommand parent;

    @Parameters(index = "0", description = "Agent ID")
    private String agentId;

    @Override
    public void run() {
        try {
            ChamberHome home = new ChamberHome(parent.parent.chamberHome);
            AgentConfigLoader loader = new AgentConfigLoader(home);
            Optional<AgentConfig> optConfig = loader.load(agentId);

            if (optConfig.isEmpty()) {
                System.err.println("Agent not found: " + agentId);
                return;
            }

            AgentConfig config = optConfig.get();
            System.out.println("Agent: " + config.getId());
            System.out.println("  Name:       " + (config.getName() != null ? config.getName() : "N/A"));
            System.out.println("  Vendor:     " + (config.getVendor() != null ? config.getVendor() : "N/A"));
            System.out.println("  Model:      " + (config.getModel() != null ? config.getModel() : "N/A"));
            System.out.println("  Key Alias:  " + (config.getKeyAlias() != null ? config.getKeyAlias() : "N/A"));
            System.out.println("  Heartbeat:  " + config.getHeartbeatIntervalSeconds() + "s");
            System.out.println("  Poll URLs:  " + (config.getPollUrls() != null ? config.getPollUrls().size() : 0));
            System.out.println("  Memory:     " + (config.getMemory().isEnabled() ? "enabled" : "disabled"));
            System.out.println("  Web Search: " + (config.getWebSearch().isEnabled() ? "enabled" : "disabled"));
            System.out.println("  MCP:        " + (config.getMcp().getEndpoints() != null ? config.getMcp().getEndpoints().size() + " endpoint(s)" : "none"));
        } catch (Exception e) {
            System.err.println("Error showing agent status: " + e.getMessage());
        }
    }
}
