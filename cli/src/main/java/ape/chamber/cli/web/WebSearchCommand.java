package ape.chamber.cli.web;

import ape.chamber.cli.util.OutputFormatter;
import ape.chamber.config.ChamberHome;
import ape.chamber.config.KeyVault;
import ape.chamber.config.KeyVaultLoader;
import ape.chamber.web.WebSearchProvider;
import ape.chamber.web.WebSearchResult;
import ape.chamber.web.providers.BraveSearchProvider;
import ape.chamber.web.providers.SerpApiProvider;
import ape.chamber.web.providers.TavilySearchProvider;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.ParentCommand;

import java.util.ArrayList;
import java.util.List;

@Command(name = "search", description = "Perform a web search", mixinStandardHelpOptions = true)
public class WebSearchCommand implements Runnable {

    @ParentCommand
    private WebCommand parent;

    @Parameters(index = "0", description = "Search query")
    private String query;

    @Option(names = "--provider", description = "Search provider (brave, tavily, serpapi)", defaultValue = "brave")
    private String provider;

    @Option(names = "--api-key", description = "API key (uses vault if not specified)")
    private String apiKey;

    @Option(names = "--max-results", description = "Maximum number of results", defaultValue = "5")
    private int maxResults;

    @Override
    public void run() {
        try {
            String key = apiKey;
            if (key == null) {
                ChamberHome home = new ChamberHome(parent.parent.chamberHome);
                KeyVaultLoader vaultLoader = new KeyVaultLoader(home);
                KeyVault vault = vaultLoader.load();
                key = vault.getKey(provider).orElse(null);
            }

            if (key == null || key.isBlank()) {
                System.err.println("No API key found for provider '" + provider + "'. "
                        + "Use --api-key or add one with 'chamber vault set " + provider + " <key>'");
                return;
            }

            WebSearchProvider searchProvider = switch (provider) {
                case "brave" -> new BraveSearchProvider(key);
                case "tavily" -> new TavilySearchProvider(key);
                case "serpapi" -> new SerpApiProvider(key);
                default -> {
                    System.err.println("Unknown search provider: " + provider);
                    yield null;
                }
            };

            if (searchProvider == null) {
                return;
            }

            List<WebSearchResult> results = searchProvider.search(query, maxResults);

            if (results.isEmpty()) {
                System.out.println("No results found for: " + query);
                return;
            }

            List<String[]> rows = new ArrayList<>();
            for (WebSearchResult result : results) {
                String snippet = result.snippet() != null ? result.snippet() : "";
                if (snippet.length() > 60) {
                    snippet = snippet.substring(0, 57) + "...";
                }
                rows.add(new String[]{result.title(), result.url(), snippet});
            }

            OutputFormatter.printTable(rows, "TITLE", "URL", "SNIPPET");
        } catch (Exception e) {
            System.err.println("Error performing web search: " + e.getMessage());
        }
    }
}
