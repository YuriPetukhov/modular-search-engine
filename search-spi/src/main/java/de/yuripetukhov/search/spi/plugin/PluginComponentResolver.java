package de.yuripetukhov.search.spi.plugin;

public interface PluginComponentResolver {
    <T> T resolve(Class<T> contract, String componentId);
}
