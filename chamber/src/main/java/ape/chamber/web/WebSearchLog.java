package ape.chamber.web;

import ape.chamber.util.FileUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;

public class WebSearchLog {

    private static final Logger logger = LoggerFactory.getLogger(WebSearchLog.class);

    private final Path logFile;

    public WebSearchLog(Path logFile) {
        this.logFile = logFile;
    }

    public void log(String provider, String query, int resultCount) {
        String line = Instant.now() + "|" + provider + "|" + query + "|" + resultCount;
        try {
            FileUtil.appendLine(logFile, line);
            logger.debug("Logged search: provider={}, query={}, results={}", provider, query, resultCount);
        } catch (IOException e) {
            logger.warn("Failed to write search log entry", e);
        }
    }
}
