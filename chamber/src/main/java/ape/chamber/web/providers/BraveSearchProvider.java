package ape.chamber.web.providers;

import ape.chamber.util.HttpUtil;
import ape.chamber.util.JsonUtil;
import ape.chamber.web.WebSearchProvider;
import ape.chamber.web.WebSearchResult;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URLEncoder;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class BraveSearchProvider implements WebSearchProvider {

    private static final Logger logger = LoggerFactory.getLogger(BraveSearchProvider.class);

    private static final String API_URL = "https://api.search.brave.com/res/v1/web/search";

    private final String apiKey;

    public BraveSearchProvider(String apiKey) {
        this.apiKey = apiKey;
    }

    @Override
    public List<WebSearchResult> search(String query, int maxResults) throws IOException, InterruptedException {
        String encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8);
        String url = API_URL + "?q=" + encodedQuery + "&count=" + maxResults;

        logger.debug("Brave search: query={}, maxResults={}", query, maxResults);

        HttpResponse<String> response = HttpUtil.get(url, Map.of(
                "X-Subscription-Token", apiKey,
                "Accept", "application/json"
        ));

        JsonNode root = JsonUtil.readTree(response.body());
        JsonNode webResults = root.path("web").path("results");

        List<WebSearchResult> results = new ArrayList<>();
        for (JsonNode node : webResults) {
            results.add(new WebSearchResult(
                    node.path("title").asText(""),
                    node.path("url").asText(""),
                    node.path("description").asText("")
            ));
        }

        logger.debug("Brave search returned {} results for query: {}", results.size(), query);
        return results;
    }

    @Override
    public String providerName() {
        return "brave";
    }
}
