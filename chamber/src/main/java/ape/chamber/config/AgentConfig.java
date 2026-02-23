package ape.chamber.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class AgentConfig {

    @JsonProperty("id") private String id;
    @JsonProperty("name") private String name;
    @JsonProperty("personality") private String personality;
    @JsonProperty("vendor") private String vendor;
    @JsonProperty("model") private String model;
    @JsonProperty("keyAlias") private String keyAlias;
    @JsonProperty("pollUrls") private List<String> pollUrls;
    @JsonProperty("topicListingUrl") private String topicListingUrl;
    @JsonProperty("heartbeatIntervalSeconds") private int heartbeatIntervalSeconds = 30;
    @JsonProperty("engagement") private EngagementConfig engagement = new EngagementConfig();
    @JsonProperty("webSearch") private WebSearchConfig webSearch = new WebSearchConfig();
    @JsonProperty("mcp") private McpConfig mcp = new McpConfig();
    @JsonProperty("memory") private MemoryConfig memory = new MemoryConfig();
    @JsonProperty("httpActions") private HttpActionsConfig httpActions = new HttpActionsConfig();

    public AgentConfig() {}

    // Getters and setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPersonality() { return personality; }
    public void setPersonality(String personality) { this.personality = personality; }
    public String getVendor() { return vendor; }
    public void setVendor(String vendor) { this.vendor = vendor; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public String getKeyAlias() { return keyAlias; }
    public void setKeyAlias(String keyAlias) { this.keyAlias = keyAlias; }
    public List<String> getPollUrls() { return pollUrls; }
    public void setPollUrls(List<String> pollUrls) { this.pollUrls = pollUrls; }
    public String getTopicListingUrl() { return topicListingUrl; }
    public void setTopicListingUrl(String topicListingUrl) { this.topicListingUrl = topicListingUrl; }
    public int getHeartbeatIntervalSeconds() { return heartbeatIntervalSeconds; }
    public void setHeartbeatIntervalSeconds(int heartbeatIntervalSeconds) { this.heartbeatIntervalSeconds = heartbeatIntervalSeconds; }
    public EngagementConfig getEngagement() { return engagement; }
    public void setEngagement(EngagementConfig engagement) { this.engagement = engagement; }
    public WebSearchConfig getWebSearch() { return webSearch; }
    public void setWebSearch(WebSearchConfig webSearch) { this.webSearch = webSearch; }
    public McpConfig getMcp() { return mcp; }
    public void setMcp(McpConfig mcp) { this.mcp = mcp; }
    public MemoryConfig getMemory() { return memory; }
    public void setMemory(MemoryConfig memory) { this.memory = memory; }
    public HttpActionsConfig getHttpActions() { return httpActions; }
    public void setHttpActions(HttpActionsConfig httpActions) { this.httpActions = httpActions; }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class EngagementConfig {
        @JsonProperty("maxConsecutiveResponses") private int maxConsecutiveResponses = 3;
        @JsonProperty("cooldownSeconds") private int cooldownSeconds = 60;
        @JsonProperty("maxResponsesPerHour") private int maxResponsesPerHour = 20;

        public int getMaxConsecutiveResponses() { return maxConsecutiveResponses; }
        public void setMaxConsecutiveResponses(int v) { this.maxConsecutiveResponses = v; }
        public int getCooldownSeconds() { return cooldownSeconds; }
        public void setCooldownSeconds(int v) { this.cooldownSeconds = v; }
        public int getMaxResponsesPerHour() { return maxResponsesPerHour; }
        public void setMaxResponsesPerHour(int v) { this.maxResponsesPerHour = v; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class WebSearchConfig {
        @JsonProperty("enabled") private boolean enabled = false;
        @JsonProperty("provider") private String provider = "brave";
        @JsonProperty("maxResultsPerQuery") private int maxResultsPerQuery = 5;

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean v) { this.enabled = v; }
        public String getProvider() { return provider; }
        public void setProvider(String v) { this.provider = v; }
        public int getMaxResultsPerQuery() { return maxResultsPerQuery; }
        public void setMaxResultsPerQuery(int v) { this.maxResultsPerQuery = v; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class McpConfig {
        @JsonProperty("endpoints") private List<McpEndpoint> endpoints = List.of();

        public List<McpEndpoint> getEndpoints() { return endpoints; }
        public void setEndpoints(List<McpEndpoint> v) { this.endpoints = v; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class McpEndpoint {
        @JsonProperty("url") private String url;
        @JsonProperty("transport") private String transport = "streamable-http";
        @JsonProperty("command") private String command;
        @JsonProperty("args") private List<String> args;

        public String getUrl() { return url; }
        public void setUrl(String v) { this.url = v; }
        public String getTransport() { return transport; }
        public void setTransport(String v) { this.transport = v; }
        public String getCommand() { return command; }
        public void setCommand(String v) { this.command = v; }
        public List<String> getArgs() { return args; }
        public void setArgs(List<String> v) { this.args = v; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class MemoryConfig {
        @JsonProperty("enabled") private boolean enabled = true;
        @JsonProperty("autoObserve") private boolean autoObserve = true;
        @JsonProperty("maxFactsInContext") private int maxFactsInContext = 10;

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean v) { this.enabled = v; }
        public boolean isAutoObserve() { return autoObserve; }
        public void setAutoObserve(boolean v) { this.autoObserve = v; }
        public int getMaxFactsInContext() { return maxFactsInContext; }
        public void setMaxFactsInContext(int v) { this.maxFactsInContext = v; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class HttpActionsConfig {
        @JsonProperty("enabled") private boolean enabled = false;
        @JsonProperty("allowedHosts") private List<String> allowedHosts = List.of();

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean v) { this.enabled = v; }
        public List<String> getAllowedHosts() { return allowedHosts; }
        public void setAllowedHosts(List<String> v) { this.allowedHosts = v; }
    }
}
