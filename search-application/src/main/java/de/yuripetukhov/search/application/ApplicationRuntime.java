package de.yuripetukhov.search.application;

import de.yuripetukhov.search.container.api.Container;
import de.yuripetukhov.search.plugin.management.api.PluginCatalog;
import de.yuripetukhov.search.plugin.management.api.PluginManager;

import java.util.Objects;

public final class ApplicationRuntime implements AutoCloseable {

    private final Container container;
    private final PluginCatalog pluginCatalog;
    private final PluginManager pluginManager;

    private boolean closed;

    public ApplicationRuntime(
            Container container,
            PluginCatalog pluginCatalog,
            PluginManager pluginManager
    ) {
        this.container = Objects.requireNonNull(
                container,
                "Container must not be null"
        );
        this.pluginCatalog = Objects.requireNonNull(
                pluginCatalog,
                "Plugin catalog must not be null"
        );
        this.pluginManager = Objects.requireNonNull(
                pluginManager,
                "Plugin manager must not be null"
        );
    }

    public Container container() {
        return container;
    }

    public PluginCatalog pluginCatalog() {
        return pluginCatalog;
    }

    @Override
    public synchronized void close() {
        if (closed) {
            return;
        }

        closed = true;
        RuntimeException failure = null;

        try {
            container.close();
        } catch (RuntimeException exception) {
            failure = exception;
        }

        try {
            pluginManager.close();
        } catch (RuntimeException exception) {
            if (failure == null) {
                failure = exception;
            } else {
                failure.addSuppressed(exception);
            }
        }

        if (failure != null) {
            throw failure;
        }
    }
}
