package ape.chamber.action;

import ape.chamber.util.HttpUtil;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

/**
 * Executes HTTP actions after validating that the target host is on the allow list.
 */
public class HttpActionExecutor {

    private static final Logger log = LoggerFactory.getLogger(HttpActionExecutor.class);

    private final List<String> allowedHosts;

    public HttpActionExecutor(List<String> allowedHosts) {
        this.allowedHosts = allowedHosts;
    }

    /**
     * Executes the given HTTP action.
     *
     * @param action the action to execute
     * @return the result containing status code, body, and success flag
     * @throws IOException              if an I/O error occurs
     * @throws InterruptedException     if the request is interrupted
     * @throws IllegalArgumentException if the action's host is not in the allowed list
     */
    public HttpActionResult execute(HttpAction action) throws IOException, InterruptedException {
        String host = URI.create(action.url()).getHost();
        if (!allowedHosts.contains(host)) {
            throw new IllegalArgumentException("Host not allowed: " + host);
        }

        log.info("Executing HTTP action: {} {}", action.method(), action.url());

        Map<String, String> headers = action.headers() != null ? action.headers() : Map.of();
        HttpResponse<String> response;

        switch (action.method().toUpperCase()) {
            case "GET" -> response = HttpUtil.get(action.url(), headers);
            case "POST" -> response = HttpUtil.post(action.url(), action.body() != null ? action.body() : "", headers);
            case "PUT" -> response = HttpUtil.put(action.url(), action.body() != null ? action.body() : "", headers);
            default -> throw new IllegalArgumentException("Unsupported HTTP method: " + action.method());
        }

        boolean success = response.statusCode() >= 200 && response.statusCode() < 300;
        log.info("HTTP action completed: {} {} -> {} (success={})",
                action.method(), action.url(), response.statusCode(), success);

        return new HttpActionResult(response.statusCode(), response.body(), success);
    }
}
