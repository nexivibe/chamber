package ape.chamber.agent;

import ape.chamber.action.HttpActionExecutor;
import ape.chamber.config.*;
import ape.chamber.conversation.ConversationPoller;
import ape.chamber.conversation.EngagementGuard;
import ape.chamber.conversation.TopicListingPoller;
import ape.chamber.llm.LlmProvider;
import ape.chamber.llm.LlmProviderFactory;
import ape.chamber.llm.LlmVendor;
import ape.chamber.mcp.McpClientManager;
import ape.chamber.memory.LuceneMemoryStore;
import ape.chamber.memory.MemoryStore;
import ape.chamber.web.*;
import ape.chamber.web.providers.BraveSearchProvider;
import ape.chamber.web.providers.SerpApiProvider;
import ape.chamber.web.providers.TavilySearchProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Collections;

/**
 * Lifecycle wrapper: initializes all components, starts the loop, handles shutdown.
 */
public class Agent {

    private static final Logger log = LoggerFactory.getLogger(Agent.class);

    private final AgentConfig config;
    private final ChamberHome home;
    private final KeyVault vault;
    private AgentLoop loop;
    private Thread thread;

    public Agent(AgentConfig config, ChamberHome home, KeyVault vault) {
        this.config = config;
        this.home = home;
        this.vault = vault;
    }

    public void start() throws IOException {
        start(false);
    }

    public void start(boolean singleShot) throws IOException {
        AgentContext context = buildContext();
        this.loop = new AgentLoop(context);
        this.loop.setSingleShot(singleShot);
        this.thread = Thread.ofVirtual()
                .name("agent-" + config.getId())
                .start(loop);
        log.info("Agent '{}' started on virtual thread", config.getId());
    }

    public void stop() {
        if (loop != null) {
            loop.stop();
        }
        if (thread != null) {
            thread.interrupt();
        }
    }

    public boolean isRunning() {
        return loop != null && loop.isRunning();
    }

    public void awaitTermination() throws InterruptedException {
        if (thread != null) {
            thread.join();
        }
    }

    public AgentConfig config() {
        return config;
    }

    private AgentContext buildContext() throws IOException {
        // LLM Provider
        LlmVendor vendor = LlmVendor.fromString(config.getVendor());
        String alias = config.getKeyAlias() != null ? config.getKeyAlias() : config.getVendor();
        String apiKey = vault.getKey(alias)
                .orElseThrow(() -> new IllegalStateException("No API key found for alias: " + alias));
        LlmProvider llmProvider = LlmProviderFactory.create(vendor, apiKey, null);

        // Conversation
        ConversationPoller conversationPoller = new ConversationPoller();
        EngagementGuard engagementGuard = new EngagementGuard(
                config.getName(),
                config.getEngagement().getMaxConsecutiveResponses(),
                config.getEngagement().getCooldownSeconds(),
                config.getEngagement().getMaxResponsesPerHour()
        );
        TopicListingPoller topicListingPoller = new TopicListingPoller();

        // Memory
        MemoryStore memoryStore = null;
        if (config.getMemory().isEnabled()) {
            memoryStore = new LuceneMemoryStore(
                    home.agentIndexDir(config.getId()),
                    home.agentFactsLog(config.getId())
            );
        }

        // MCP
        McpClientManager mcpClientManager = null;
        if (config.getMcp() != null && config.getMcp().getEndpoints() != null && !config.getMcp().getEndpoints().isEmpty()) {
            mcpClientManager = new McpClientManager(config.getMcp().getEndpoints());
        }

        // Web Search
        WebSearchProvider webSearchProvider = null;
        WebBrowser webBrowser = null;
        WebSearchCache webSearchCache = null;
        WebSearchLog webSearchLog = null;
        if (config.getWebSearch().isEnabled()) {
            String searchAlias = config.getWebSearch().getProvider();
            String searchKey = vault.getKey(searchAlias).orElse(null);

            if (searchKey != null) {
                webSearchProvider = switch (searchAlias) {
                    case "brave" -> new BraveSearchProvider(searchKey);
                    case "tavily" -> new TavilySearchProvider(searchKey);
                    case "serpapi" -> new SerpApiProvider(searchKey);
                    default -> {
                        log.warn("Unknown web search provider: {}", searchAlias);
                        yield null;
                    }
                };
            }

            webBrowser = new WebBrowser();
            webSearchCache = new WebSearchCache(home.webCacheDir());
            webSearchLog = new WebSearchLog(home.logsDir().resolve("web-search.log"));
        }

        // HTTP Actions
        HttpActionExecutor httpActionExecutor = null;
        if (config.getHttpActions().isEnabled()) {
            httpActionExecutor = new HttpActionExecutor(
                    config.getHttpActions().getAllowedHosts() != null
                            ? config.getHttpActions().getAllowedHosts()
                            : Collections.emptyList()
            );
        }

        return new AgentContext(
                config,
                llmProvider,
                conversationPoller,
                engagementGuard,
                topicListingPoller,
                memoryStore,
                mcpClientManager,
                webSearchProvider,
                webBrowser,
                webSearchCache,
                webSearchLog,
                httpActionExecutor
        );
    }
}
