package ape.chamber.cli.memory;

import ape.chamber.config.ChamberHome;
import ape.chamber.memory.LuceneMemoryStore;
import picocli.CommandLine.Command;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.ParentCommand;

@Command(name = "delete", description = "Delete a fact from agent memory", mixinStandardHelpOptions = true)
public class MemoryDeleteCommand implements Runnable {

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

                boolean deleted = store.delete(factId);
                if (deleted) {
                    System.out.println("Fact '" + factId + "' deleted");
                } else {
                    System.err.println("Fact not found: " + factId);
                }
            }
        } catch (Exception e) {
            System.err.println("Error deleting fact: " + e.getMessage());
        }
    }
}
