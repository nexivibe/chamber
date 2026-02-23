package ape.chamber.cli.memory;

import ape.chamber.cli.util.OutputFormatter;
import ape.chamber.config.ChamberHome;
import ape.chamber.memory.Fact;
import ape.chamber.memory.LuceneMemoryStore;
import picocli.CommandLine.Command;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.ParentCommand;

import java.util.ArrayList;
import java.util.List;

@Command(name = "list", description = "List all facts for an agent", mixinStandardHelpOptions = true)
public class MemoryListCommand implements Runnable {

    @ParentCommand
    private MemoryCommand parent;

    @Parameters(index = "0", description = "Agent ID")
    private String agentId;

    @Override
    public void run() {
        try {
            ChamberHome home = new ChamberHome(parent.parent.chamberHome);

            try (LuceneMemoryStore store = new LuceneMemoryStore(
                    home.agentIndexDir(agentId), home.agentFactsLog(agentId))) {

                List<Fact> facts = store.list(0, 1000);

                if (facts.isEmpty()) {
                    System.out.println("No facts stored for agent: " + agentId);
                    return;
                }

                List<String[]> rows = new ArrayList<>();
                for (Fact fact : facts) {
                    String content = fact.getContent();
                    if (content.length() > 80) {
                        content = content.substring(0, 77) + "...";
                    }
                    String tags = fact.getTags() != null ? String.join(", ", fact.getTags()) : "";
                    rows.add(new String[]{
                            fact.getId(),
                            content,
                            tags,
                            fact.isShareable() ? "yes" : "no",
                            fact.getTimestamp().toString()
                    });
                }

                OutputFormatter.printTable(rows, "ID", "CONTENT", "TAGS", "SHARED", "TIMESTAMP");
            }
        } catch (Exception e) {
            System.err.println("Error listing memory: " + e.getMessage());
        }
    }
}
