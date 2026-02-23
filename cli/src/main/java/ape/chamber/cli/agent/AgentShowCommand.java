package ape.chamber.cli.agent;

import ape.chamber.cli.util.OutputFormatter;
import ape.chamber.config.AgentConfig;
import ape.chamber.config.AgentConfigLoader;
import ape.chamber.config.ChamberHome;
import picocli.CommandLine.Command;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.ParentCommand;

import java.util.Optional;

@Command(name = "show", description = "Show full agent configuration as JSON", mixinStandardHelpOptions = true)
public class AgentShowCommand implements Runnable {

    @ParentCommand
    private AgentCommand parent;

    @Parameters(index = "0", description = "Agent ID")
    private String agentId;

    @Override
    public void run() {
        try {
            ChamberHome home = new ChamberHome(parent.parent.chamberHome);
            AgentConfigLoader loader = new AgentConfigLoader(home);
            Optional<AgentConfig> config = loader.load(agentId);

            if (config.isEmpty()) {
                System.err.println("Agent not found: " + agentId);
                return;
            }

            OutputFormatter.printJson(config.get());
        } catch (Exception e) {
            System.err.println("Error showing agent: " + e.getMessage());
        }
    }
}
