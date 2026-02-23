package ape.chamber.config;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class KeyVault {

    private final Map<String, List<String>> keys = new LinkedHashMap<>();

    @JsonAnySetter
    public void setKeys(String vendor, List<String> vendorKeys) {
        keys.put(vendor, new ArrayList<>(vendorKeys));
    }

    @JsonAnyGetter
    public Map<String, List<String>> getKeys() {
        return keys;
    }

    public Optional<String> getKey(String alias) {
        List<String> vendorKeys = keys.get(alias);
        if (vendorKeys == null || vendorKeys.isEmpty()) {
            return Optional.empty();
        }
        // Random selection for load balancing
        int index = ThreadLocalRandom.current().nextInt(vendorKeys.size());
        return Optional.of(vendorKeys.get(index));
    }

    public void addKey(String alias, String key) {
        keys.computeIfAbsent(alias, k -> new ArrayList<>()).add(key);
    }

    public boolean removeKey(String alias, String key) {
        List<String> vendorKeys = keys.get(alias);
        if (vendorKeys == null) return false;
        boolean removed = vendorKeys.remove(key);
        if (vendorKeys.isEmpty()) {
            keys.remove(alias);
        }
        return removed;
    }

    public boolean removeAlias(String alias) {
        return keys.remove(alias) != null;
    }

    public Set<String> aliases() {
        return Collections.unmodifiableSet(keys.keySet());
    }

    public int keyCount(String alias) {
        List<String> vendorKeys = keys.get(alias);
        return vendorKeys == null ? 0 : vendorKeys.size();
    }
}
