package de.yuripetukhov.search.application;

import de.yuripetukhov.search.plugin.management.api.PluginManagementProvider;
import java.util.*;

public final class PluginManagementProviderResolver {
    public PluginManagementProvider resolve() {
        List<PluginManagementProvider> providers = ServiceLoader.load(PluginManagementProvider.class)
                .stream().map(ServiceLoader.Provider::get).toList();
        if (providers.isEmpty()) throw new IllegalStateException("PluginManagementProvider is not available in classpath");
        if (providers.size() > 1) throw new IllegalStateException("Multiple PluginManagementProvider implementations found");
        return providers.get(0);
    }
}
