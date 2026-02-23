package ape.chamber.cli.memory;

import ape.chamber.config.ChamberHome;
import ape.chamber.memory.Fact;
import ape.chamber.memory.LuceneMemoryStore;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.ParentCommand;

import java.util.Arrays;
import java.util.List;

@Command(name = "add", description = "Add a fact to agent memory", mixinStandardHelpOptions = true)
public class MemoryAddCommand implements Runnable {

    @ParentCommand
    private MemoryCommand parent;

    @Parameters(index = "0", description = "Agent ID")
    private String agentId;

    @Parameters(index = "1", description = "Fact content")
    private String content;

    @Option(names = "--tags", description = "Comma-separated tags")
    private String tags;

    @Override
    public void run() {
        try {
            ChamberHome home = new ChamberHome(parent.parent.chamberHome);

            try (LuceneMemoryStore store = new LuceneMemoryStore(
                    home.agentIndexDir(agentId), home.agentFactsLog(agentId))) {

                List<String> tagList = List.of();
                if (tags != null && !tags.isBlank()) {
                    tagList = Arrays.asList(tags.split(","));
                }

                Fact fact = Fact.create(agentId, content, tagList, "cli");
                String factId = store.store(fact);

                System.out.println("Fact stored with ID: " + factId);
            }
        } catch (Exception e) {
            System.err.println("Error adding fact: " + e.getMessage());
        }
    }
}
