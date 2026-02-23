package ape.chamber.cli.agent;

import ape.chamber.config.AgentConfig;
import ape.chamber.config.AgentConfigLoader;
import ape.chamber.config.ChamberHome;
import ape.chamber.util.JsonUtil;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.ParentCommand;

import java.nio.file.Files;
import java.nio.file.Path;

@Command(name = "create", description = "Create a new agent configuration", mixinStandardHelpOptions = true)
public class AgentCreateCommand implements Runnable {

    @ParentCommand
    private AgentCommand parent;

    @Option(names = "--from-file", description = "Load agent configuration from a JSON file")
    private String fromFile;

    @Option(names = "--id", description = "Agent ID")
    private String id;

    @Option(names = "--name", description = "Agent display name")
    private String name;

    @Option(names = "--vendor", description = "LLM vendor (openai, anthropic, grok)")
    private String vendor;

    @Option(names = "--model", description = "LLM model name")
    private String model;

    @Option(names = "--personality", description = "Agent personality / system prompt")
    private String personality;

    @Override
    public void run() {
        try {
            ChamberHome home = new ChamberHome(parent.parent.chamberHome);
            AgentConfigLoader loader = new AgentConfigLoader(home);
            AgentConfig config;

            if (fromFile != null) {
                Path filePath = Path.of(fromFile);
                if (!Files.exists(filePath)) {
                    System.err.println("File not found: " + fromFile);
                    return;
                }
                config = JsonUtil.fromJson(filePath, AgentConfig.class);
            } else {
                if (id == null || id.isBlank()) {
                    System.err.println("--id is required when not using --from-file");
                    return;
                }
                config = new AgentConfig();
                config.setId(id);
                config.setName(name != null ? name : id);
                config.setVendor(vendor);
                config.setModel(model);
                config.setPersonality(personality);
            }

            if (config.getId() == null || config.getId().isBlank()) {
                System.err.println("Agent ID is required");
                return;
            }

            loader.save(config);
            System.out.println("Agent '" + config.getId() + "' created at " + home.agentFile(config.getId()));
        } catch (Exception e) {
            System.err.println("Error creating agent: " + e.getMessage());
        }
    }
}
