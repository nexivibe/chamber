package ape.chamber.action;

public record HttpActionResult(int statusCode, String body, boolean success) {
}
