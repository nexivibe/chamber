package ape.chamber.conversation;

import ape.chamber.util.HttpUtil;
import ape.chamber.util.JsonUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.Map;

public class ConversationPoller {

    private static final Logger log = LoggerFactory.getLogger(ConversationPoller.class);

    public ConversationPoller() {}

    /**
     * Polls the given URL for a conversation snapshot.
     *
     * @param url     the base conversation URL
     * @param agentId the agent identifier to pass as a query parameter
     * @return the parsed ConversationSnapshot
     * @throws IOException          if an I/O error occurs
     * @throws InterruptedException if the request is interrupted
     */
    public ConversationSnapshot poll(String url, String agentId) throws IOException, InterruptedException {
        String fullUrl = url + "?agentId=" + agentId;
        log.debug("Polling conversation at {}", fullUrl);

        HttpResponse<String> response = HttpUtil.get(fullUrl, Map.of());

        if (response.statusCode() != 200) {
            log.warn("Unexpected status code {} from {}", response.statusCode(), fullUrl);
            throw new IOException("Unexpected status code " + response.statusCode() + " from " + fullUrl);
        }

        ConversationSnapshot snapshot = JsonUtil.fromJson(response.body(), ConversationSnapshot.class);
        log.debug("Received snapshot for conversation {} with {} messages",
                snapshot.conversationId(),
                snapshot.messages() != null ? snapshot.messages().size() : 0);

        return snapshot;
    }
}
