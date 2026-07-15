package de.yuripetukhov.search.application;

import de.yuripetukhov.search.container.api.ContainerProvider;

import java.util.List;
import java.util.ServiceLoader;

public final class ContainerProviderResolver {

    public ContainerProvider resolve() {
        List<ContainerProvider> providers =
                ServiceLoader.load(ContainerProvider.class)
                        .stream()
                        .map(ServiceLoader.Provider::get)
                        .toList();

        if (providers.isEmpty()) {
            throw new IllegalStateException(
                    "ContainerProvider is not available in classpath"
            );
        }

        if (providers.size() > 1) {
            String providerNames = providers.stream()
                    .map(provider -> provider.getClass().getName())
                    .sorted()
                    .reduce(
                            (left, right) -> left + ", " + right
                    )
                    .orElse("");

            throw new IllegalStateException(
                    "Multiple ContainerProvider implementations found: "
                            + providerNames
            );
        }

        return providers.get(0);
    }
}
