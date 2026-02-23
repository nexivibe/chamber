package ape.chamber.llm;

import java.io.IOException;

public interface LlmProvider {

    LlmResponse send(LlmRequest request) throws IOException, InterruptedException;

    LlmVendor vendor();
}
