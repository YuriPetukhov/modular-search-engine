package de.yuripetukhov.search.container.api;

public interface Container
        extends ComponentResolver, AutoCloseable {

    @Override
    void close();
}
