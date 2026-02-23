package ape.chamber.llm;

import ape.chamber.llm.anthropic.AnthropicProvider;
import ape.chamber.llm.grok.GrokProvider;
import ape.chamber.llm.openai.OpenAiProvider;

public final class LlmProviderFactory {

    private LlmProviderFactory() {}

    public static LlmProvider create(LlmVendor vendor, String apiKey, String baseUrlOverride) {
        return switch (vendor) {
            case OPENAI -> baseUrlOverride != null && !baseUrlOverride.isBlank()
                    ? new OpenAiProvider(apiKey, baseUrlOverride)
                    : new OpenAiProvider(apiKey);
            case ANTHROPIC -> new AnthropicProvider(apiKey);
            case GROK -> new GrokProvider(apiKey);
        };
    }
}
