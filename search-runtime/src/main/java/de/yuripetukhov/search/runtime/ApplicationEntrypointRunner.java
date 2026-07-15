package de.yuripetukhov.search.runtime;

import de.yuripetukhov.search.container.api.ComponentKey;
import de.yuripetukhov.search.container.api.Container;
import de.yuripetukhov.search.spi.application.ApplicationEntrypoint;

import java.util.Objects;

public final class ApplicationEntrypointRunner {

    public void run(Container container) {
        Objects.requireNonNull(container, "Container must not be null");

        ComponentBindings bindings = container.resolve(
                RuntimeComponents.COMPONENT_BINDINGS
        );

        String entrypointId = bindings.requiredId(
                RuntimeBindingKeys.APPLICATION_ENTRYPOINT
        );

        ApplicationEntrypoint entrypoint = container.resolve(
                ComponentKey.of(
                        ApplicationEntrypoint.class,
                        entrypointId
                )
        );

        entrypoint.run();
    }
}
