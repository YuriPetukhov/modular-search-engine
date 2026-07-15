package de.yuripetukhov.search.plugin.management.internal;

import de.yuripetukhov.search.container.api.ComponentKey;
import de.yuripetukhov.search.container.api.ComponentRegistrar;
import de.yuripetukhov.search.plugin.management.api.ComponentInfo;
import de.yuripetukhov.search.spi.plugin.PluginComponentFactory;
import de.yuripetukhov.search.spi.plugin.PluginComponentResolver;
import de.yuripetukhov.search.spi.plugin.PluginRegistrar;
import java.util.*;

final class ContainerBackedPluginRegistrar implements PluginRegistrar {
    private final ComponentRegistrar registrar;
    private final List<ComponentInfo> components = new ArrayList<>();
    ContainerBackedPluginRegistrar(ComponentRegistrar registrar) { this.registrar = Objects.requireNonNull(registrar); }

    @Override public <T> void register(Class<T> contract, String id,
                                       PluginComponentFactory<? extends T> factory) {
        Objects.requireNonNull(contract); Objects.requireNonNull(factory);
        ComponentKey<T> key = ComponentKey.of(contract,id);
        registrar.register(key, resolver -> factory.create(new PluginComponentResolver() {
            @Override public <D> D resolve(Class<D> contract, String componentId) {
                return resolver.resolve(ComponentKey.of(contract, componentId));
            }
        }));
        components.add(new ComponentInfo(contract.getName(), key.id()));
    }
    List<ComponentInfo> components() { return List.copyOf(components); }
}
