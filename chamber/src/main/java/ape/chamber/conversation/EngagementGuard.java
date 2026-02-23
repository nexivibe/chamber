package ape.chamber.conversation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class EngagementGuard {

    private static final Logger log = LoggerFactory.getLogger(EngagementGuard.class);

    private final String agentName;
    private final int maxConsecutive;
    private final int cooldownSeconds;
    private final int maxPerHour;

    private final Map<String, String> lastKnownHashes = new HashMap<>();
    private final Map<String, Deque<Instant>> responseTimestamps = new HashMap<>();
    private final Map<String, Integer> consecutiveCounts = new HashMap<>();

    public EngagementGuard(String agentName, int maxConsecutive, int cooldownSeconds, int maxPerHour) {
        this.agentName = agentName;
        this.maxConsecutive = maxConsecutive;
        this.cooldownSeconds = cooldownSeconds;
        this.maxPerHour = maxPerHour;
    }

    /**
     * Evaluates whether the agent should respond to the given conversation snapshot.
     *
     * @param conversationUrl the URL identifying the conversation
     * @param snapshot        the current conversation snapshot
     * @return a PollResult indicating whether the agent should respond and why
     */
    public PollResult evaluate(String conversationUrl, ConversationSnapshot snapshot) {
        String currentHash = snapshot.contentHash();
        String previousHash = lastKnownHashes.get(conversationUrl);

        // Check 1: Has the conversation changed?
        if (previousHash != null && previousHash.equals(currentHash)) {
            log.debug("Conversation {} has not changed (hash: {})", conversationUrl, currentHash);
            return new PollResult(snapshot, false, false, "Conversation has not changed");
        }

        // Check 2: Is the last speaker someone other than this agent?
        Optional<String> lastSpeaker = snapshot.lastSpeaker();
        if (lastSpeaker.isPresent() && lastSpeaker.get().equals(agentName)) {
            log.debug("Last speaker in {} is self ({}), skipping", conversationUrl, agentName);
            return new PollResult(snapshot, true, false, "Last speaker is self (" + agentName + ")");
        }

        // Check 3: Are consecutive responses under the limit?
        int consecutive = consecutiveCounts.getOrDefault(conversationUrl, 0);
        if (consecutive >= maxConsecutive) {
            log.debug("Consecutive response limit reached for {} ({}/{})", conversationUrl, consecutive, maxConsecutive);
            return new PollResult(snapshot, true, false,
                    "Consecutive response limit reached (" + consecutive + "/" + maxConsecutive + ")");
        }

        // Check 4: Has the cooldown elapsed?
        Deque<Instant> timestamps = responseTimestamps.get(conversationUrl);
        if (timestamps != null && !timestamps.isEmpty()) {
            Instant lastResponse = timestamps.peekLast();
            Duration elapsed = Duration.between(lastResponse, Instant.now());
            if (elapsed.getSeconds() < cooldownSeconds) {
                log.debug("Cooldown not elapsed for {} ({} seconds remaining)",
                        conversationUrl, cooldownSeconds - elapsed.getSeconds());
                return new PollResult(snapshot, true, false,
                        "Cooldown not elapsed (" + elapsed.getSeconds() + "s of " + cooldownSeconds + "s)");
            }
        }

        // Check 5: Is the hourly rate under the limit?
        if (timestamps != null) {
            Instant oneHourAgo = Instant.now().minus(Duration.ofHours(1));
            long responsesInLastHour = timestamps.stream()
                    .filter(t -> t.isAfter(oneHourAgo))
                    .count();
            if (responsesInLastHour >= maxPerHour) {
                log.debug("Hourly rate limit reached for {} ({}/{})", conversationUrl, responsesInLastHour, maxPerHour);
                return new PollResult(snapshot, true, false,
                        "Hourly rate limit reached (" + responsesInLastHour + "/" + maxPerHour + ")");
            }
        }

        log.debug("Agent should respond to conversation {}", conversationUrl);
        return new PollResult(snapshot, true, true, "All engagement checks passed");
    }

    /**
     * Records that a response was sent to the given conversation.
     * Updates hashes, timestamps, and consecutive counts.
     *
     * @param conversationUrl the URL identifying the conversation
     */
    public void recordResponse(String conversationUrl) {
        // Update the hash to the current snapshot's hash (caller should have stored it)
        // We increment consecutive count since the agent just responded
        consecutiveCounts.merge(conversationUrl, 1, Integer::sum);

        // Record the timestamp
        responseTimestamps.computeIfAbsent(conversationUrl, k -> new ArrayDeque<>()).addLast(Instant.now());

        // Prune old timestamps (older than 1 hour)
        pruneTimestamps(conversationUrl);

        log.debug("Recorded response for {}. Consecutive: {}", conversationUrl,
                consecutiveCounts.get(conversationUrl));
    }

    /**
     * Updates the last known hash for a conversation without recording a response.
     * This is useful when the conversation changed but the agent chose not to respond,
     * or to reset consecutive counts when someone else speaks.
     *
     * @param conversationUrl the URL identifying the conversation
     * @param hash            the content hash to record
     */
    public void recordHash(String conversationUrl, String hash) {
        String previousHash = lastKnownHashes.put(conversationUrl, hash);
        if (previousHash != null && !previousHash.equals(hash)) {
            // Conversation changed -- reset consecutive count since someone else spoke
            consecutiveCounts.put(conversationUrl, 0);
            log.debug("Hash updated for {}. Consecutive count reset.", conversationUrl);
        }
    }

    private void pruneTimestamps(String conversationUrl) {
        Deque<Instant> timestamps = responseTimestamps.get(conversationUrl);
        if (timestamps == null) {
            return;
        }
        Instant oneHourAgo = Instant.now().minus(Duration.ofHours(1));
        while (!timestamps.isEmpty() && timestamps.peekFirst().isBefore(oneHourAgo)) {
            timestamps.pollFirst();
        }
    }
}
