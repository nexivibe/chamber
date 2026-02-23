package ape.chamber.llm;

import java.util.List;

public record LlmMessage(
        LlmRole role,
        String content,
        String name,
        List<ToolCall> toolCalls,
        String toolCallId
) {

    public static LlmMessage user(String name, String content) {
        return new LlmMessage(LlmRole.USER, content, name, List.of(), null);
    }

    public static LlmMessage assistant(String content) {
        return new LlmMessage(LlmRole.ASSISTANT, content, null, List.of(), null);
    }

    public static LlmMessage assistant(String content, List<ToolCall> toolCalls) {
        return new LlmMessage(LlmRole.ASSISTANT, content, null, toolCalls != null ? toolCalls : List.of(), null);
    }

    public static LlmMessage system(String content) {
        return new LlmMessage(LlmRole.SYSTEM, content, null, List.of(), null);
    }

    public static LlmMessage toolResult(String toolCallId, String content) {
        return new LlmMessage(LlmRole.TOOL, content, null, List.of(), toolCallId);
    }
}
