package ape.chamber.agent;

import ape.chamber.action.HttpActionExecutor;
import ape.chamber.config.AgentConfig;
import ape.chamber.conversation.ConversationPoller;
import ape.chamber.conversation.EngagementGuard;
import ape.chamber.conversation.TopicListingPoller;
import ape.chamber.llm.LlmProvider;
import ape.chamber.mcp.McpClientManager;
import ape.chamber.memory.MemoryStore;
import ape.chamber.web.WebBrowser;
import ape.chamber.web.WebSearchCache;
import ape.chamber.web.WebSearchLog;
import ape.chamber.web.WebSearchProvider;

/**
 * Bundles all runtime dependencies for an agent.
 */
public class AgentContext {

    private final AgentConfig config;
    private final LlmProvider llmProvider;
    private final ConversationPoller conversationPoller;
    private final EngagementGuard engagementGuard;
    private final TopicListingPoller topicListingPoller;
    private final MemoryStore memoryStore;
    private final McpClientManager mcpClientManager;
    private final WebSearchProvider webSearchProvider;
    private final WebBrowser webBrowser;
    private final WebSearchCache webSearchCache;
    private final WebSearchLog webSearchLog;
    private final HttpActionExecutor httpActionExecutor;

    public AgentContext(AgentConfig config,
                        LlmProvider llmProvider,
                        ConversationPoller conversationPoller,
                        EngagementGuard engagementGuard,
                        TopicListingPoller topicListingPoller,
                        MemoryStore memoryStore,
                        McpClientManager mcpClientManager,
                        WebSearchProvider webSearchProvider,
                        WebBrowser webBrowser,
                        WebSearchCache webSearchCache,
                        WebSearchLog webSearchLog,
                        HttpActionExecutor httpActionExecutor) {
        this.config = config;
        this.llmProvider = llmProvider;
        this.conversationPoller = conversationPoller;
        this.engagementGuard = engagementGuard;
        this.topicListingPoller = topicListingPoller;
        this.memoryStore = memoryStore;
        this.mcpClientManager = mcpClientManager;
        this.webSearchProvider = webSearchProvider;
        this.webBrowser = webBrowser;
        this.webSearchCache = webSearchCache;
        this.webSearchLog = webSearchLog;
        this.httpActionExecutor = httpActionExecutor;
    }

    public AgentConfig config() { return config; }
    public LlmProvider llmProvider() { return llmProvider; }
    public ConversationPoller conversationPoller() { return conversationPoller; }
    public EngagementGuard engagementGuard() { return engagementGuard; }
    public TopicListingPoller topicListingPoller() { return topicListingPoller; }
    public MemoryStore memoryStore() { return memoryStore; }
    public McpClientManager mcpClientManager() { return mcpClientManager; }
    public WebSearchProvider webSearchProvider() { return webSearchProvider; }
    public WebBrowser webBrowser() { return webBrowser; }
    public WebSearchCache webSearchCache() { return webSearchCache; }
    public WebSearchLog webSearchLog() { return webSearchLog; }
    public HttpActionExecutor httpActionExecutor() { return httpActionExecutor; }
}
