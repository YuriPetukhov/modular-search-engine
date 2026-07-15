package de.yuripetukhov.search.runtime;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public final class MapComponentBindings implements ComponentBindings {

    private final Map<String, String> bindings;

    public MapComponentBindings(Map<String, String> bindings) {
        Objects.requireNonNull(bindings, "Bindings must not be null");

        Map<String, String> normalized = new LinkedHashMap<>();

        for (Map.Entry<String, String> entry : bindings.entrySet()) {
            String key = requireText(entry.getKey(), "Binding key");
            String id = requireText(entry.getValue(), "Component ID");
            normalized.put(key, id);
        }

        this.bindings = Map.copyOf(normalized);
    }

    @Override
    public String requiredId(String bindingKey) {
        String normalizedKey = requireText(bindingKey, "Binding key");
        String componentId = bindings.get(normalizedKey);

        if (componentId == null) {
            throw new IllegalStateException(
                    "Required component binding is missing: "
                            + normalizedKey
            );
        }

        return componentId;
    }

    @Override
    public Map<String, String> snapshot() {
        return bindings;
    }

    private String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + " must not be blank"
            );
        }

        return value.trim();
    }
}
