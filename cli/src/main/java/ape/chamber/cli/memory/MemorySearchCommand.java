package ape.chamber.cli.memory;

import ape.chamber.cli.util.OutputFormatter;
import ape.chamber.config.ChamberHome;
import ape.chamber.memory.FactQuery;
import ape.chamber.memory.FactResult;
import ape.chamber.memory.LuceneMemoryStore;
import picocli.CommandLine.Command;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.ParentCommand;

import java.util.ArrayList;
import java.util.List;

@Command(name = "search", description = "Search agent memory", mixinStandardHelpOptions = true)
public class MemorySearchCommand implements Runnable {

    @ParentCommand
    private MemoryCommand parent;

    @Parameters(index = "0", description = "Agent ID")
    private String agentId;

    @Parameters(index = "1", description = "Search query")
    private String query;

    @Override
    public void run() {
        try {
            ChamberHome home = new ChamberHome(parent.parent.chamberHome);

            try (LuceneMemoryStore store = new LuceneMemoryStore(
                    home.agentIndexDir(agentId), home.agentFactsLog(agentId))) {

                FactQuery factQuery = FactQuery.text(query, 20);
                List<FactResult> results = store.search(factQuery);

                if (results.isEmpty()) {
                    System.out.println("No results found for query: " + query);
                    return;
                }

                List<String[]> rows = new ArrayList<>();
                for (FactResult result : results) {
                    String content = result.fact().getContent();
                    if (content.length() > 80) {
                        content = content.substring(0, 77) + "...";
                    }
                    rows.add(new String[]{
                            result.fact().getId(),
                            content,
                            String.format("%.2f", result.score()),
                            result.fact().isShareable() ? "yes" : "no"
                    });
                }

                OutputFormatter.printTable(rows, "ID", "CONTENT", "SCORE", "SHARED");
            }
        } catch (Exception e) {
            System.err.println("Error searching memory: " + e.getMessage());
        }
    }
}
