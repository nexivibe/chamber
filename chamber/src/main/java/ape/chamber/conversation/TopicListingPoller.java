package ape.chamber.conversation;

import ape.chamber.util.HttpUtil;
import ape.chamber.util.JsonUtil;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class TopicListingPoller {

    private static final Logger log = LoggerFactory.getLogger(TopicListingPoller.class);

    public TopicListingPoller() {}

    /**
     * Discovers conversation URLs from a topic listing endpoint.
     * The endpoint is expected to return JSON with a "topics" array,
     * where each element has a "url" field.
     *
     * @param listingUrl the URL of the topic listing endpoint
     * @return a list of conversation URLs
     * @throws IOException          if an I/O error occurs
     * @throws InterruptedException if the request is interrupted
     */
    public List<String> discoverUrls(String listingUrl) throws IOException, InterruptedException {
        log.debug("Discovering topic URLs from {}", listingUrl);

        HttpResponse<String> response = HttpUtil.get(listingUrl, Map.of());

        if (response.statusCode() != 200) {
            log.warn("Unexpected status code {} from {}", response.statusCode(), listingUrl);
            throw new IOException("Unexpected status code " + response.statusCode() + " from " + listingUrl);
        }

        JsonNode root = JsonUtil.readTree(response.body());
        JsonNode topicsNode = root.get("topics");

        if (topicsNode == null || !topicsNode.isArray()) {
            log.warn("No 'topics' array found in response from {}", listingUrl);
            return List.of();
        }

        List<String> urls = new ArrayList<>();
        for (JsonNode topic : topicsNode) {
            JsonNode urlNode = topic.get("url");
            if (urlNode != null && urlNode.isTextual()) {
                urls.add(urlNode.asText());
            }
        }

        log.debug("Discovered {} topic URLs from {}", urls.size(), listingUrl);
        return urls;
    }
}
