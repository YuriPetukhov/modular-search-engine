package de.yuripetukhov.search.container.api;

public interface ComponentRegistrar {

    <T> void register(
            ComponentKey<T> key,
            ComponentFactory<? extends T> factory
    );
}
