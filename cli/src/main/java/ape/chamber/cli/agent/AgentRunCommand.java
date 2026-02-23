package ape.chamber.cli.agent;

import ape.chamber.agent.Agent;
import ape.chamber.config.AgentConfig;
import ape.chamber.config.AgentConfigLoader;
import ape.chamber.config.ChamberHome;
import ape.chamber.config.KeyVault;
import ape.chamber.config.KeyVaultLoader;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.ParentCommand;

import java.util.Optional;

@Command(name = "run", description = "Run an agent", mixinStandardHelpOptions = true)
public class AgentRunCommand implements Runnable {

    @ParentCommand
    private AgentCommand parent;

    @Parameters(index = "0", description = "Agent ID")
    private String agentId;

    @Option(names = "--once", description = "Run a single poll cycle then exit")
    private boolean once;

    @Override
    public void run() {
        try {
            ChamberHome home = new ChamberHome(parent.parent.chamberHome);
            AgentConfigLoader configLoader = new AgentConfigLoader(home);
            Optional<AgentConfig> optConfig = configLoader.load(agentId);

            if (optConfig.isEmpty()) {
                System.err.println("Agent not found: " + agentId);
                return;
            }

            AgentConfig config = optConfig.get();
            KeyVaultLoader vaultLoader = new KeyVaultLoader(home);
            KeyVault vault = vaultLoader.load();

            Agent agent = new Agent(config, home, vault);
            System.out.println("Starting agent '" + agentId + "'...");

            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                System.out.println("Shutting down agent '" + agentId + "'...");
                agent.stop();
            }));

            agent.start(once);
            agent.awaitTermination();

            System.out.println("Agent '" + agentId + "' terminated");
        } catch (Exception e) {
            System.err.println("Error running agent: " + e.getMessage());
        }
    }
}
