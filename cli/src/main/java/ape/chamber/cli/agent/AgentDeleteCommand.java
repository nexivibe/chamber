package ape.chamber.cli.agent;

import ape.chamber.config.AgentConfigLoader;
import ape.chamber.config.ChamberHome;
import picocli.CommandLine.Command;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.ParentCommand;

@Command(name = "delete", description = "Delete an agent configuration", mixinStandardHelpOptions = true)
public class AgentDeleteCommand implements Runnable {

    @ParentCommand
    private AgentCommand parent;

    @Parameters(index = "0", description = "Agent ID")
    private String agentId;

    @Override
    public void run() {
        try {
            ChamberHome home = new ChamberHome(parent.parent.chamberHome);
            AgentConfigLoader loader = new AgentConfigLoader(home);

            boolean deleted = loader.delete(agentId);
            if (deleted) {
                System.out.println("Agent '" + agentId + "' deleted");
            } else {
                System.err.println("Agent not found: " + agentId);
            }
        } catch (Exception e) {
            System.err.println("Error deleting agent: " + e.getMessage());
        }
    }
}
