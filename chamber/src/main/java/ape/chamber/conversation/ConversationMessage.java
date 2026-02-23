package ape.chamber.conversation;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ConversationMessage(
        String name,
        String role,
        String content,
        Instant timestamp
) {}
