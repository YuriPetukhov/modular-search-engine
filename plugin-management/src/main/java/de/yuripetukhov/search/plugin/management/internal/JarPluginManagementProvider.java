package de.yuripetukhov.search.plugin.management.internal;

import de.yuripetukhov.search.plugin.management.api.*;

public final class JarPluginManagementProvider implements PluginManagementProvider {
    @Override public PluginManager createManager() { return new JarPluginManager(); }
}
