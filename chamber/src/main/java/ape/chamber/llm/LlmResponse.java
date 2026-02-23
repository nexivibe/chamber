package ape.chamber.llm;

import java.util.List;

public record LlmResponse(
        String content,
        List<ToolCall> toolCalls,
        String finishReason,
        LlmUsage usage
) {

    public boolean hasToolCalls() {
        return toolCalls != null && !toolCalls.isEmpty();
    }
}
