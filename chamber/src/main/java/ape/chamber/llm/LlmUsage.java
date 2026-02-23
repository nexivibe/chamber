package ape.chamber.llm;

public record LlmUsage(int promptTokens, int completionTokens, int totalTokens) {
}
