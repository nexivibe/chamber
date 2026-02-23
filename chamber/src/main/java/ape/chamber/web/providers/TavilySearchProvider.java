package ape.chamber.web.providers;

import ape.chamber.util.HttpUtil;
import ape.chamber.util.JsonUtil;
import ape.chamber.web.WebSearchProvider;
import ape.chamber.web.WebSearchResult;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class TavilySearchProvider implements WebSearchProvider {

    private static final Logger logger = LoggerFactory.getLogger(TavilySearchProvider.class);

    private static final String API_URL = "https://api.tavily.com/search";

    private final String apiKey;

    public TavilySearchProvider(String apiKey) {
        this.apiKey = apiKey;
    }

    @Override
    public List<WebSearchResult> search(String query, int maxResults) throws IOException, InterruptedException {
        String requestBody = JsonUtil.toJson(Map.of(
                "query", query,
                "max_results", maxResults,
                "api_key", apiKey
        ));

        logger.debug("Tavily search: query={}, maxResults={}", query, maxResults);

        HttpResponse<String> response = HttpUtil.post(API_URL, requestBody, Map.of(
                "Content-Type", "application/json",
                "Accept", "application/json"
        ));

        JsonNode root = JsonUtil.readTree(response.body());
        JsonNode resultsNode = root.path("results");

        List<WebSearchResult> results = new ArrayList<>();
        for (JsonNode node : resultsNode) {
            results.add(new WebSearchResult(
                    node.path("title").asText(""),
                    node.path("url").asText(""),
                    node.path("content").asText("")
            ));
        }

        logger.debug("Tavily search returned {} results for query: {}", results.size(), query);
        return results;
    }

    @Override
    public String providerName() {
        return "tavily";
    }
}
