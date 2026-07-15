package de.yuripetukhov.search.plugin.management.internal;

import de.yuripetukhov.search.container.api.ComponentKey;
import de.yuripetukhov.search.container.api.Container;
import de.yuripetukhov.search.container.api.ContainerBuilder;
import de.yuripetukhov.search.container.internal.MapContainerProvider;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ContainerBackedPluginRegistrarTest {

    @Test
    void shouldRegisterComponentsAndResolvePluginDependencies() {
        ContainerBuilder builder = new MapContainerProvider().createBuilder();
        ContainerBackedPluginRegistrar registrar = new ContainerBackedPluginRegistrar(builder);

        registrar.register(MessageSource.class, "source", ignored -> () -> "hello");
        registrar.register(
                GreetingService.class,
                "greeting",
                resolver -> new GreetingService(
                        resolver.resolve(MessageSource.class, "source")
                )
        );

        try (Container container = builder.build()) {
            GreetingService service = container.resolve(
                    ComponentKey.of(GreetingService.class, "greeting")
            );

            assertEquals("hello", service.greet());
            assertEquals(
                    List.of(
                            new de.yuripetukhov.search.plugin.management.api.ComponentInfo(
                                    MessageSource.class.getName(),
                                    "source"
                            ),
                            new de.yuripetukhov.search.plugin.management.api.ComponentInfo(
                                    GreetingService.class.getName(),
                                    "greeting"
                            )
                    ),
                    registrar.components()
            );
        }
    }

    private interface MessageSource {
        String message();
    }

    private record GreetingService(MessageSource source) {
        String greet() {
            return source.message();
        }
    }
}
