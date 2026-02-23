package ape.chamber.mcp;

import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks active MCP session connection state by endpoint.
 */
public class McpSessionStore {

    private final Map<String, Boolean> connectionStatus = new ConcurrentHashMap<>();

    public void markConnected(String endpoint) {
        connectionStatus.put(endpoint, Boolean.TRUE);
    }

    public void markDisconnected(String endpoint) {
        connectionStatus.put(endpoint, Boolean.FALSE);
    }

    public boolean isConnected(String endpoint) {
        return connectionStatus.getOrDefault(endpoint, Boolean.FALSE);
    }

    public Map<String, Boolean> getAll() {
        return Collections.unmodifiableMap(connectionStatus);
    }
}
