package ape.chamber.cli.memory;

import ape.chamber.config.ChamberHome;
import ape.chamber.memory.LuceneMemoryStore;
import picocli.CommandLine.Command;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.ParentCommand;

@Command(name = "share", description = "Mark a fact as shareable across agents", mixinStandardHelpOptions = true)
public class MemoryShareCommand implements Runnable {

    @ParentCommand
    private MemoryCommand parent;

    @Parameters(index = "0", description = "Agent ID")
    private String agentId;

    @Parameters(index = "1", description = "Fact ID")
    private String factId;

    @Override
    public void run() {
        try {
            ChamberHome home = new ChamberHome(parent.parent.chamberHome);

            try (LuceneMemoryStore store = new LuceneMemoryStore(
                    home.agentIndexDir(agentId), home.agentFactsLog(agentId))) {

                store.markShareable(factId, true);
                System.out.println("Fact '" + factId + "' marked as shareable");
            }
        } catch (Exception e) {
            System.err.println("Error sharing fact: " + e.getMessage());
        }
    }
}
