package de.yuripetukhov.search.application;

import de.yuripetukhov.search.plugin.management.api.ComponentInfo;
import de.yuripetukhov.search.plugin.management.api.PluginInfo;
import de.yuripetukhov.search.runtime.ApplicationEntrypointRunner;
import de.yuripetukhov.search.runtime.ComponentBindings;
import de.yuripetukhov.search.runtime.RuntimeComponents;

import java.nio.file.Path;
import java.util.Map;

public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        if (args.length != 1) {
            throw new IllegalArgumentException(
                    "Expected one argument: path to application.properties"
            );
        }

        ApplicationBootstrap bootstrap = new ApplicationBootstrap(
                new ApplicationConfigurationReader(),
                new ContainerProviderResolver(),
                new PluginManagementProviderResolver()
        );

        try (ApplicationRuntime runtime =
                     bootstrap.start(Path.of(args[0]))) {

            printPluginCatalog(runtime);
            printActiveBindings(runtime);

            new ApplicationEntrypointRunner().run(
                    runtime.container()
            );
        }
    }

    private static void printPluginCatalog(
            ApplicationRuntime runtime
    ) {
        System.out.println(
                "Loaded plugins: "
                        + runtime.pluginCatalog().plugins().size()
        );

        for (PluginInfo plugin : runtime.pluginCatalog().plugins()) {
            System.out.println(plugin.id() + " " + plugin.version());

            for (ComponentInfo component : plugin.components()) {
                System.out.println(
                        "  "
                                + component.contractName()
                                + " / "
                                + component.componentId()
                );
            }
        }
    }

    private static void printActiveBindings(
            ApplicationRuntime runtime
    ) {
        ComponentBindings bindings = runtime.container().resolve(
                RuntimeComponents.COMPONENT_BINDINGS
        );

        System.out.println("Active component bindings:");

        bindings.snapshot()
                .entrySet()
                .stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> System.out.println(
                        "  " + entry.getKey() + " = " + entry.getValue()
                ));
    }
}
