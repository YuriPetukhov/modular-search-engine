package de.yuripetukhov.search.container.api;

public interface ComponentResolver {

    <T> T resolve(ComponentKey<T> key);
}
