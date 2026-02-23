package ape.chamber.conversation;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PollResult(
        ConversationSnapshot snapshot,
        boolean changed,
        boolean shouldRespond,
        String reason
) {}
