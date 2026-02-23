package ape.chamber.conversation;

import ape.chamber.util.HashUtil;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;
import java.util.Optional;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ConversationSnapshot(
        String conversationId,
        List<ConversationMessage> messages,
        JsonNode metadata
) {

    /**
     * Returns the name of the author of the last message, if any messages exist.
     */
    public Optional<String> lastSpeaker() {
        if (messages == null || messages.isEmpty()) {
            return Optional.empty();
        }
        return Optional.ofNullable(messages.get(messages.size() - 1).name());
    }

    /**
     * Computes an MD5 hash of all message contents concatenated together.
     */
    public String contentHash() {
        if (messages == null || messages.isEmpty()) {
            return HashUtil.md5("");
        }
        StringBuilder sb = new StringBuilder();
        for (ConversationMessage message : messages) {
            if (message.content() != null) {
                sb.append(message.content());
            }
        }
        return HashUtil.md5(sb.toString());
    }
}
