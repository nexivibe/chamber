package ape.chamber.web;

import ape.chamber.util.FileUtil;
import ape.chamber.util.HashUtil;
import ape.chamber.util.JsonUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

public class WebSearchCache {

    private static final Logger logger = LoggerFactory.getLogger(WebSearchCache.class);

    private final Path cacheDir;

    public WebSearchCache(Path cacheDir) {
        this.cacheDir = cacheDir;
    }

    public Optional<List<WebSearchResult>> get(String query) {
        Path cacheFile = resolveCacheFile(query);
        if (!Files.exists(cacheFile)) {
            logger.debug("Cache miss for query: {}", query);
            return Optional.empty();
        }
        try {
            String json = FileUtil.readString(cacheFile);
            List<WebSearchResult> results = JsonUtil.mapper().readValue(
                    json, new TypeReference<List<WebSearchResult>>() {});
            logger.debug("Cache hit for query: {} ({} results)", query, results.size());
            return Optional.of(results);
        } catch (IOException e) {
            logger.warn("Failed to read cache file for query: {}", query, e);
            return Optional.empty();
        }
    }

    public void put(String query, List<WebSearchResult> results) {
        Path cacheFile = resolveCacheFile(query);
        try {
            JsonUtil.writeToFile(cacheFile, results);
            logger.debug("Cached {} results for query: {}", results.size(), query);
        } catch (IOException e) {
            logger.warn("Failed to write cache file for query: {}", query, e);
        }
    }

    private Path resolveCacheFile(String query) {
        String hash = HashUtil.md5(query);
        return cacheDir.resolve(hash + ".json");
    }
}
