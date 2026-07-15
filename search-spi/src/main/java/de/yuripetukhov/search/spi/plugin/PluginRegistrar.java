package de.yuripetukhov.search.spi.plugin;

public interface PluginRegistrar {
    <T> void register(Class<T> contract, String componentId,
                      PluginComponentFactory<? extends T> factory);
}
