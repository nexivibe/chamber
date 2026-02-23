package ape.chamber.llm.grok;

import ape.chamber.llm.*;
import ape.chamber.llm.openai.OpenAiProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

public class GrokProvider implements LlmProvider {

    private static final Logger log = LoggerFactory.getLogger(GrokProvider.class);

    private final OpenAiProvider delegate;

    public GrokProvider(String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("API key must not be null or blank");
        }
        this.delegate = new OpenAiProvider(apiKey, "https://api.x.ai");
        log.debug("Initialized GrokProvider with base URL https://api.x.ai");
    }

    @Override
    public LlmVendor vendor() {
        return LlmVendor.GROK;
    }

    @Override
    public LlmResponse send(LlmRequest request) throws IOException, InterruptedException {
        log.debug("Delegating Grok request to OpenAI-compatible endpoint for model {}", request.model());
        return delegate.send(request);
    }
}
