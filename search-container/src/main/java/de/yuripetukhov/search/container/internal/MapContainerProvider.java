package de.yuripetukhov.search.container.internal;

import de.yuripetukhov.search.container.api.ContainerBuilder;
import de.yuripetukhov.search.container.api.ContainerProvider;

public final class MapContainerProvider implements ContainerProvider {

    @Override
    public ContainerBuilder createBuilder() {
        return new MapContainerBuilder();
    }
}
