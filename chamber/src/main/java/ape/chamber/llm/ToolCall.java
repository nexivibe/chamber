package ape.chamber.llm;

public record ToolCall(String id, String name, String argumentsJson) {
}
