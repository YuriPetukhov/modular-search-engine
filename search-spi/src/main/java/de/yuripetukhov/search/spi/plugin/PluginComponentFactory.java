package de.yuripetukhov.search.spi.plugin;

@FunctionalInterface
public interface PluginComponentFactory<T> {
    T create(PluginComponentResolver resolver);
}
