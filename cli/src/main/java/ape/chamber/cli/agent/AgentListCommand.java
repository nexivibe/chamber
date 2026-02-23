package ape.chamber.cli.agent;

import ape.chamber.cli.util.OutputFormatter;
import ape.chamber.config.AgentConfig;
import ape.chamber.config.AgentConfigLoader;
import ape.chamber.config.ChamberHome;
import picocli.CommandLine.Command;
import picocli.CommandLine.ParentCommand;

import java.util.ArrayList;
import java.util.List;

@Command(name = "list", description = "List all agent configurations", mixinStandardHelpOptions = true)
public class AgentListCommand implements Runnable {

    @ParentCommand
    private AgentCommand parent;

    @Override
    public void run() {
        try {
            ChamberHome home = new ChamberHome(parent.parent.chamberHome);
            AgentConfigLoader loader = new AgentConfigLoader(home);
            List<AgentConfig> configs = loader.loadAll();

            if (configs.isEmpty()) {
                System.out.println("No agents configured. Use 'chamber agent create' to create one.");
                return;
            }

            List<String[]> rows = new ArrayList<>();
            for (AgentConfig config : configs) {
                rows.add(new String[]{
                        config.getId(),
                        config.getName(),
                        config.getVendor() != null ? config.getVendor() : "",
                        config.getModel() != null ? config.getModel() : ""
                });
            }

            OutputFormatter.printTable(rows, "ID", "NAME", "VENDOR", "MODEL");
        } catch (Exception e) {
            System.err.println("Error listing agents: " + e.getMessage());
        }
    }
}
