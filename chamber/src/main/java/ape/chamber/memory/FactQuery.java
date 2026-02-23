package ape.chamber.memory;

import java.util.List;

public record FactQuery(String queryText, List<String> tags, boolean shareableOnly, int maxResults) {

    public static FactQuery text(String queryText, int max) {
        return new FactQuery(queryText, List.of(), false, max);
    }

    public static FactQuery byTag(String tag, int max) {
        return new FactQuery(null, List.of(tag), false, max);
    }
}
