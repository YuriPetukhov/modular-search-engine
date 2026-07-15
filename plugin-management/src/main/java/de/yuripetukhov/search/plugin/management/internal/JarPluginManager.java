package de.yuripetukhov.search.plugin.management.internal;

import de.yuripetukhov.search.container.api.ComponentRegistrar;
import de.yuripetukhov.search.plugin.management.api.*;
import de.yuripetukhov.search.spi.plugin.Plugin;
import java.io.IOException;
import java.net.*;
import java.nio.file.Path;
import java.util.*;

final class JarPluginManager implements PluginManager {
    private final List<URLClassLoader> loaders = new ArrayList<>();
    private boolean loaded;
    private boolean closed;

    @Override public PluginCatalog loadAll(Path directory, ComponentRegistrar registrar) {
        if (closed) throw new PluginManagementException("Plugin manager is closed");
        if (loaded) throw new PluginManagementException("Plugins are already loaded");
        List<PluginDescriptor> descriptors = new JarPluginDiscovery().discover(directory).stream()
                .map(new PluginDescriptorReader()::read).toList();
        List<PluginInfo> infos = new ArrayList<>();
        for (PluginDescriptor d : new PluginLoadPlanner().plan(descriptors)) infos.add(load(d,registrar));
        loaded=true;
        return new ImmutablePluginCatalog(infos);
    }

    private PluginInfo load(PluginDescriptor d, ComponentRegistrar registrar) {
        URLClassLoader loader;
        try { loader = new URLClassLoader(new URL[]{d.jarPath().toUri().toURL()}, Plugin.class.getClassLoader()); }
        catch (IOException e) { throw new PluginManagementException("Cannot create class loader for " + d.jarPath(),e); }
        try {
            Class<?> raw = Class.forName(d.mainClass(),true,loader);
            if (!Plugin.class.isAssignableFrom(raw))
                throw new PluginManagementException("Entry class does not implement Plugin: " + d.mainClass());
            Plugin plugin = Plugin.class.cast(raw.getDeclaredConstructor().newInstance());
            ContainerBackedPluginRegistrar pr = new ContainerBackedPluginRegistrar(registrar);
            plugin.register(pr);
            loaders.add(loader);
            return new PluginInfo(d.id(),d.version(),d.mainClass(),d.jarPath(),d.requiredPluginIds(),pr.components());
        } catch (ReflectiveOperationException | RuntimeException e) {
            try { loader.close(); } catch (IOException ignored) { }
            if (e instanceof PluginManagementException pme) throw pme;
            throw new PluginManagementException("Failed to load plugin " + d.id(),e);
        }
    }

    @Override public void close() {
        if (closed) return;
        closed=true;
        for (URLClassLoader loader : loaders) try { loader.close(); } catch (IOException e) {
            throw new PluginManagementException("Failed to close plugin class loader",e);
        }
        loaders.clear();
    }
}
