package de.yuripetukhov.search.application;

import de.yuripetukhov.search.container.api.ContainerProvider;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class ContainerProviderResolverTest {

    @Test
    void shouldLoadContainerProviderFromClasspath() {
        ContainerProvider provider =
                new ContainerProviderResolver().resolve();

        assertNotNull(provider);
    }
}
