package de.yuripetukhov.search.plugin.management.api;

import java.util.Objects;

public record ComponentInfo(String contractName, String componentId) {
    public ComponentInfo {
        Objects.requireNonNull(contractName, "Contract name must not be null");
        Objects.requireNonNull(componentId, "Component ID must not be null");
    }
}
