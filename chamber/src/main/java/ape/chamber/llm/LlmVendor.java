package ape.chamber.llm;

public enum LlmVendor {
    OPENAI,
    ANTHROPIC,
    GROK;

    public static LlmVendor fromString(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Vendor string must not be null or blank");
        }
        return switch (value.strip().toUpperCase()) {
            case "OPENAI" -> OPENAI;
            case "ANTHROPIC" -> ANTHROPIC;
            case "GROK" -> GROK;
            default -> throw new IllegalArgumentException("Unknown LLM vendor: " + value);
        };
    }
}
