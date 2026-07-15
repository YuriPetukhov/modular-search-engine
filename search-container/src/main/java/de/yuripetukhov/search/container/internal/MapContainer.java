package de.yuripetukhov.search.container.internal;

import de.yuripetukhov.search.container.api.ComponentFactory;
import de.yuripetukhov.search.container.api.ComponentKey;
import de.yuripetukhov.search.container.api.Container;
import de.yuripetukhov.search.container.api.ContainerException;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

final class MapContainer implements Container {

    private final Map<ComponentKey<?>, ComponentFactory<?>> definitions;
    private final Map<ComponentKey<?>, Object> singletons = new HashMap<>();
    private final List<Object> creationOrder = new ArrayList<>();

    private final ThreadLocal<Deque<ComponentKey<?>>> resolutionPath =
            ThreadLocal.withInitial(ArrayDeque::new);

    private boolean closed;

    MapContainer(
            Map<ComponentKey<?>, ComponentFactory<?>> definitions
    ) {
        this.definitions = Objects.requireNonNull(
                definitions,
                "Component definitions must not be null"
        );
    }

    @Override
    public synchronized <T> T resolve(ComponentKey<T> key) {
        ensureOpen();
        Objects.requireNonNull(key, "Component key must not be null");

        Object singleton = singletons.get(key);

        if (singleton != null) {
            return key.contract().cast(singleton);
        }

        ComponentFactory<?> factory = definitions.get(key);

        if (factory == null) {
            throw new ContainerException(
                    "Component is not registered: " + key
            );
        }

        Deque<ComponentKey<?>> path = resolutionPath.get();

        if (path.contains(key)) {
            throw new ContainerException(
                    "Circular dependency detected: "
                            + formatCircularPath(path, key)
            );
        }

        path.push(key);

        try {
            Object created = factory.create(this);

            if (created == null) {
                throw new ContainerException(
                        "Component factory returned null: " + key
                );
            }

            if (!key.contract().isInstance(created)) {
                throw new ContainerException(
                        "Component does not implement contract "
                                + key.contract().getName()
                                + ": "
                                + created.getClass().getName()
                );
            }

            singletons.put(key, created);
            creationOrder.add(created);
            return key.contract().cast(created);
        } catch (ContainerException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new ContainerException(
                    "Failed to create component: " + key,
                    exception
            );
        } finally {
            path.pop();

            if (path.isEmpty()) {
                resolutionPath.remove();
            }
        }
    }

    @Override
    public void close() {
        List<Object> componentsToClose;

        synchronized (this) {
            if (closed) {
                return;
            }

            closed = true;
            componentsToClose = new ArrayList<>(creationOrder);
            singletons.clear();
            creationOrder.clear();
            resolutionPath.remove();
        }

        Collections.reverse(componentsToClose);

        Set<Object> alreadyClosed = Collections.newSetFromMap(
                new IdentityHashMap<>()
        );

        ContainerException failure = null;

        for (Object component : componentsToClose) {
            if (!(component instanceof AutoCloseable closeable)
                    || !alreadyClosed.add(component)) {
                continue;
            }

            try {
                closeable.close();
            } catch (Exception exception) {
                if (failure == null) {
                    failure = new ContainerException(
                            "Failed to close container components",
                            exception
                    );
                } else {
                    failure.addSuppressed(exception);
                }
            }
        }

        if (failure != null) {
            throw failure;
        }
    }

    private void ensureOpen() {
        if (closed) {
            throw new ContainerException(
                    "Container is already closed"
            );
        }
    }

    private String formatCircularPath(
            Deque<ComponentKey<?>> path,
            ComponentKey<?> repeatedKey
    ) {
        StringBuilder result = new StringBuilder();

        path.descendingIterator().forEachRemaining(
                key -> result.append(key).append(" -> ")
        );

        return result.append(repeatedKey).toString();
    }
}
