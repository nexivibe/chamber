package ape.chamber.mcp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import ape.chamber.util.JsonUtil;

public record McpToolDescriptor(String name, String description, JsonNode inputSchema) {

    /**
     * Converts this descriptor into the OpenAI function-calling tool definition format.
     *
     * @return a JsonNode representing {@code {"type":"function","function":{...}}}
     */
    public JsonNode toToolDefinition() {
        ObjectNode functionNode = JsonUtil.mapper().createObjectNode();
        functionNode.put("name", name);
        functionNode.put("description", description);
        functionNode.set("parameters", inputSchema);

        ObjectNode toolNode = JsonUtil.mapper().createObjectNode();
        toolNode.put("type", "function");
        toolNode.set("function", functionNode);
        return toolNode;
    }
}
