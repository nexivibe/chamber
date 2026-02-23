package ape.chamber.web;

import java.io.IOException;
import java.util.List;

public interface WebSearchProvider {

    List<WebSearchResult> search(String query, int maxResults) throws IOException, InterruptedException;

    String providerName();
}
