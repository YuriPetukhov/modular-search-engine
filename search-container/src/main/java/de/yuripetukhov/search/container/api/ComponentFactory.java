package de.yuripetukhov.search.container.api;

@FunctionalInterface
public interface ComponentFactory<T> {

    T create(ComponentResolver resolver);
}
