package ape.chamber.action;

import java.util.Map;

public record HttpAction(String method, String url, Map<String, String> headers, String body) {
}
