package ape.chamber.memory;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public class Fact {

    @JsonProperty("id") private String id;
    @JsonProperty("agentId") private String agentId;
    @JsonProperty("content") private String content;
    @JsonProperty("tags") private List<String> tags;
    @JsonProperty("source") private String source;
    @JsonProperty("timestamp") private Instant timestamp;
    @JsonProperty("shareable") private boolean shareable;

    public Fact() {}

    public Fact(String id, String agentId, String content, List<String> tags,
                String source, Instant timestamp, boolean shareable) {
        this.id = id;
        this.agentId = agentId;
        this.content = content;
        this.tags = tags;
        this.source = source;
        this.timestamp = timestamp;
        this.shareable = shareable;
    }

    public static Fact create(String agentId, String content, List<String> tags, String source) {
        return new Fact(
                UUID.randomUUID().toString(),
                agentId,
                content,
                tags,
                source,
                Instant.now(),
                false
        );
    }

    // Getters and setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getAgentId() { return agentId; }
    public void setAgentId(String agentId) { this.agentId = agentId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public List<String> getTags() { return tags; }
    public void setTags(List<String> tags) { this.tags = tags; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }
    public boolean isShareable() { return shareable; }
    public void setShareable(boolean shareable) { this.shareable = shareable; }
}
