package de.yuripetukhov.search.container;

import de.yuripetukhov.search.container.api.ComponentKey;
import de.yuripetukhov.search.container.api.Container;
import de.yuripetukhov.search.container.api.ContainerBuilder;
import de.yuripetukhov.search.container.api.ContainerException;
import de.yuripetukhov.search.container.internal.MapContainerProvider;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MapContainerTest {

    private static final ComponentKey<GreetingService> GREETING =
            ComponentKey.of(GreetingService.class, "greeting");

    @Test
    void shouldReturnTheSameSingletonInstance() {
        ContainerBuilder builder =
                new MapContainerProvider().createBuilder();

        builder.register(GREETING, resolver -> new GreetingService());

        Container container = builder.build();

        GreetingService first = container.resolve(GREETING);
        GreetingService second = container.resolve(GREETING);

        assertSame(first, second);
    }

    @Test
    void shouldRejectDuplicateRegistration() {
        ContainerBuilder builder =
                new MapContainerProvider().createBuilder();

        builder.register(GREETING, resolver -> new GreetingService());

        ContainerException exception = assertThrows(
                ContainerException.class,
                () -> builder.register(
                        GREETING,
                        resolver -> new GreetingService()
                )
        );

        assertTrue(
                exception.getMessage().contains(
                        "Duplicate component registration"
                )
        );
    }

    @Test
    void shouldRejectMissingComponent() {
        Container container =
                new MapContainerProvider()
                        .createBuilder()
                        .build();

        assertThrows(
                ContainerException.class,
                () -> container.resolve(GREETING)
        );
    }

    @Test
    void shouldDetectCircularDependency() {
        ComponentKey<FirstService> firstKey =
                ComponentKey.of(FirstService.class, "first");

        ComponentKey<SecondService> secondKey =
                ComponentKey.of(SecondService.class, "second");

        ContainerBuilder builder =
                new MapContainerProvider().createBuilder();

        builder.register(
                firstKey,
                resolver -> new FirstService(
                        resolver.resolve(secondKey)
                )
        );

        builder.register(
                secondKey,
                resolver -> new SecondService(
                        resolver.resolve(firstKey)
                )
        );

        Container container = builder.build();

        assertThrows(
                ContainerException.class,
                () -> container.resolve(firstKey)
        );
    }

    @Test
    void shouldCloseCreatedComponentsInReverseOrder() {
        ComponentKey<CloseableService> dependencyKey =
                ComponentKey.of(CloseableService.class, "dependency");

        ComponentKey<DependentService> dependentKey =
                ComponentKey.of(DependentService.class, "dependent");

        List<String> closeOrder = new ArrayList<>();
        ContainerBuilder builder =
                new MapContainerProvider().createBuilder();

        builder.register(
                dependencyKey,
                ignored -> new CloseableService(
                        "dependency",
                        closeOrder
                )
        );

        builder.register(
                dependentKey,
                resolver -> new DependentService(
                        resolver.resolve(dependencyKey),
                        closeOrder
                )
        );

        Container container = builder.build();
        container.resolve(dependentKey);
        container.close();

        assertEquals(
                List.of("dependent", "dependency"),
                closeOrder
        );
    }

    @Test
    void shouldCloseSharedObjectOnlyOnceAndCloseIdempotently() {
        ComponentKey<CloseableService> firstKey =
                ComponentKey.of(CloseableService.class, "first");

        ComponentKey<CloseableService> secondKey =
                ComponentKey.of(CloseableService.class, "second");

        List<String> closeEvents = new ArrayList<>();
        CloseableService shared = new CloseableService(
                "shared",
                closeEvents
        );

        ContainerBuilder builder =
                new MapContainerProvider().createBuilder();

        builder.register(firstKey, ignored -> shared);
        builder.register(secondKey, ignored -> shared);

        Container container = builder.build();
        container.resolve(firstKey);
        container.resolve(secondKey);

        container.close();
        container.close();

        assertEquals(List.of("shared"), closeEvents);
    }

    @Test
    void shouldRejectResolutionAfterClose() {
        ContainerBuilder builder =
                new MapContainerProvider().createBuilder();

        builder.register(GREETING, resolver -> new GreetingService());

        Container container = builder.build();
        container.close();

        ContainerException exception = assertThrows(
                ContainerException.class,
                () -> container.resolve(GREETING)
        );

        assertTrue(exception.getMessage().contains("closed"));
    }

    private static final class GreetingService {
    }

    private record FirstService(SecondService dependency) {
    }

    private record SecondService(FirstService dependency) {
    }

    private static final class CloseableService
            implements AutoCloseable {

        private final String name;
        private final List<String> closeEvents;

        private CloseableService(
                String name,
                List<String> closeEvents
        ) {
            this.name = name;
            this.closeEvents = closeEvents;
        }

        @Override
        public void close() {
            closeEvents.add(name);
        }
    }

    private static final class DependentService
            implements AutoCloseable {

        @SuppressWarnings("unused")
        private final CloseableService dependency;
        private final List<String> closeEvents;

        private DependentService(
                CloseableService dependency,
                List<String> closeEvents
        ) {
            this.dependency = dependency;
            this.closeEvents = closeEvents;
        }

        @Override
        public void close() {
            closeEvents.add("dependent");
        }
    }
}
