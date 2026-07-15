package de.yuripetukhov.search.plugin.management.internal;

import de.yuripetukhov.search.plugin.management.api.PluginCatalog;
import de.yuripetukhov.search.plugin.management.api.PluginInfo;
import java.util.List;

record ImmutablePluginCatalog(List<PluginInfo> plugins) implements PluginCatalog {
    ImmutablePluginCatalog { plugins = List.copyOf(plugins); }
}
