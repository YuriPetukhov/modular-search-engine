package de.yuripetukhov.search.container.api;

import java.util.Objects;

public record ComponentKey<T>(Class<T> contract, String id) {

    public ComponentKey {
        Objects.requireNonNull(contract, "Component contract must not be null");

        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Component ID must not be blank");
        }

        id = id.trim();
    }

    public static <T> ComponentKey<T> of(Class<T> contract, String id) {
        return new ComponentKey<>(contract, id);
    }

    @Override
    public String toString() {
        return contract.getName() + ":" + id;
    }
}
