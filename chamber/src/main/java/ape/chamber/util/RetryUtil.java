package ape.chamber.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.Callable;

public final class RetryUtil {

    private static final Logger log = LoggerFactory.getLogger(RetryUtil.class);

    private RetryUtil() {}

    public static <T> T withRetry(String operationName, int maxAttempts, long initialDelayMs, Callable<T> action) throws Exception {
        Exception lastException = null;
        long delay = initialDelayMs;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                return action.call();
            } catch (Exception e) {
                lastException = e;
                if (attempt < maxAttempts) {
                    log.warn("{} failed (attempt {}/{}), retrying in {}ms: {}",
                            operationName, attempt, maxAttempts, delay, e.getMessage());
                    Thread.sleep(delay);
                    delay = Math.min(delay * 2, 30_000);
                }
            }
        }
        throw lastException;
    }
}
