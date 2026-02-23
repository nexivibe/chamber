package ape.chamber.cli.agent;

import ape.chamber.config.AgentConfig;
import ape.chamber.config.AgentConfigLoader;
import ape.chamber.config.ChamberHome;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.ParentCommand;

import java.util.Optional;

@Command(name = "edit", description = "Edit an existing agent configuration", mixinStandardHelpOptions = true)
public class AgentEditCommand implements Runnable {

    @ParentCommand
    private AgentCommand parent;

    @Parameters(index = "0", description = "Agent ID")
    private String agentId;

    @Option(names = "--name", description = "Update agent display name")
    private String name;

    @Option(names = "--model", description = "Update LLM model name")
    private String model;

    @Option(names = "--personality", description = "Update agent personality / system prompt")
    private String personality;

    @Option(names = "--vendor", description = "Update LLM vendor")
    private String vendor;

    @Override
    public void run() {
        try {
            ChamberHome home = new ChamberHome(parent.parent.chamberHome);
            AgentConfigLoader loader = new AgentConfigLoader(home);
            Optional<AgentConfig> existing = loader.load(agentId);

            if (existing.isEmpty()) {
                System.err.println("Agent not found: " + agentId);
                return;
            }

            AgentConfig config = existing.get();
            boolean changed = false;

            if (name != null) {
                config.setName(name);
                changed = true;
            }
            if (model != null) {
                config.setModel(model);
                changed = true;
            }
            if (personality != null) {
                config.setPersonality(personality);
                changed = true;
            }
            if (vendor != null) {
                config.setVendor(vendor);
                changed = true;
            }

            if (!changed) {
                System.out.println("No changes specified. Use --name, --model, --vendor, or --personality.");
                return;
            }

            loader.save(config);
            System.out.println("Agent '" + agentId + "' updated");
        } catch (Exception e) {
            System.err.println("Error editing agent: " + e.getMessage());
        }
    }
}
