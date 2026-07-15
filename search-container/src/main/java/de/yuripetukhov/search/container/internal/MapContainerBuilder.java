package de.yuripetukhov.search.container.internal;

import de.yuripetukhov.search.container.api.ComponentFactory;
import de.yuripetukhov.search.container.api.ComponentKey;
import de.yuripetukhov.search.container.api.Container;
import de.yuripetukhov.search.container.api.ContainerBuilder;
import de.yuripetukhov.search.container.api.ContainerException;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

final class MapContainerBuilder implements ContainerBuilder {

    private final Map<ComponentKey<?>, ComponentFactory<?>> definitions =
            new LinkedHashMap<>();

    private boolean built;

    @Override
    public <T> void register(
            ComponentKey<T> key,
            ComponentFactory<? extends T> factory
    ) {
        ensureOpen();
        Objects.requireNonNull(key, "Component key must not be null");
        Objects.requireNonNull(factory, "Component factory must not be null");

        ComponentFactory<?> previous = definitions.putIfAbsent(key, factory);

        if (previous != null) {
            throw new ContainerException(
                    "Duplicate component registration: " + key
            );
        }
    }

    @Override
    public Container build() {
        ensureOpen();
        built = true;
        return new MapContainer(Map.copyOf(definitions));
    }

    private void ensureOpen() {
        if (built) {
            throw new ContainerException(
                    "Container builder is already closed"
            );
        }
    }
}
