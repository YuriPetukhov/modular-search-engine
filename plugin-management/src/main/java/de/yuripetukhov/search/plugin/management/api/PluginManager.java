package de.yuripetukhov.search.plugin.management.api;

import de.yuripetukhov.search.container.api.ComponentRegistrar;
import java.nio.file.Path;

public interface PluginManager extends AutoCloseable {
    PluginCatalog loadAll(Path pluginsDirectory, ComponentRegistrar registrar);
    @Override void close();
}
