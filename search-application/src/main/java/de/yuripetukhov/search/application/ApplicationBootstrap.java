package de.yuripetukhov.search.application;

import de.yuripetukhov.search.container.api.Container;
import de.yuripetukhov.search.container.api.ComponentKey;
import de.yuripetukhov.search.container.api.ContainerBuilder;
import de.yuripetukhov.search.core.source.DefaultSourceSyncService;
import de.yuripetukhov.search.core.source.InMemorySourceRegistry;
import de.yuripetukhov.search.core.source.SourceDocumentNormalizer;
import de.yuripetukhov.search.plugin.management.api.PluginCatalog;
import de.yuripetukhov.search.plugin.management.api.PluginManagementComponents;
import de.yuripetukhov.search.plugin.management.api.PluginManager;
import de.yuripetukhov.search.runtime.ComponentBindings;
import de.yuripetukhov.search.runtime.MapComponentBindings;
import de.yuripetukhov.search.runtime.MapRuntimeSettings;
import de.yuripetukhov.search.runtime.RuntimeBindingKeys;
import de.yuripetukhov.search.runtime.RuntimeComponents;
import de.yuripetukhov.search.runtime.RuntimeSettings;
import de.yuripetukhov.search.spi.search.SearchService;
import de.yuripetukhov.search.spi.source.DocumentSourceProvider;
import de.yuripetukhov.search.spi.source.SourceComponents;
import de.yuripetukhov.search.spi.source.SourceSyncService;

import java.nio.file.Path;
import java.util.Objects;

public final class ApplicationBootstrap {

    private final ApplicationConfigurationReader
            configurationReader;

    private final ContainerProviderResolver
            containerProviderResolver;

    private final PluginManagementProviderResolver
            pluginManagementProviderResolver;

    public ApplicationBootstrap(
            ApplicationConfigurationReader configurationReader,
            ContainerProviderResolver containerProviderResolver,
            PluginManagementProviderResolver
                    pluginManagementProviderResolver
    ) {
        this.configurationReader = Objects.requireNonNull(
                configurationReader,
                "Configuration reader must not be null"
        );
        this.containerProviderResolver = Objects.requireNonNull(
                containerProviderResolver,
                "Container provider resolver must not be null"
        );
        this.pluginManagementProviderResolver =
                Objects.requireNonNull(
                        pluginManagementProviderResolver,
                        "Plugin management provider resolver "
                                + "must not be null"
                );
    }

    public ApplicationRuntime start(Path configurationPath) {
        ApplicationConfiguration configuration =
                configurationReader.read(configurationPath);

        ContainerBuilder containerBuilder =
                containerProviderResolver
                        .resolve()
                        .createBuilder();

        containerBuilder.register(
                RuntimeComponents.COMPONENT_BINDINGS,
                ignored -> new MapComponentBindings(
                        configuration.componentBindings()
                )
        );

        containerBuilder.register(
                RuntimeComponents.RUNTIME_SETTINGS,
                ignored -> new MapRuntimeSettings(
                        configuration.runtimeSettings()
                )
        );

        PluginManager pluginManager =
                pluginManagementProviderResolver
                        .resolve()
                        .createManager();

        try {
            PluginCatalog pluginCatalog =
                    pluginManager.loadAll(
                            configuration.pluginsDirectory(),
                            containerBuilder
                    );

            containerBuilder.register(
                    ComponentKey.of(
                            PluginCatalog.class,
                            PluginManagementComponents
                                    .PLUGIN_CATALOG_ID
                    ),
                    ignored -> pluginCatalog
            );

            registerSourceSyncService(containerBuilder);

            Container container =
                    containerBuilder.build();

            return new ApplicationRuntime(
                    container,
                    pluginCatalog,
                    pluginManager
            );
        } catch (RuntimeException exception) {
            pluginManager.close();
            throw exception;
        }
    }

    private void registerSourceSyncService(
            ContainerBuilder containerBuilder
    ) {
        containerBuilder.register(
                ComponentKey.of(
                        SourceSyncService.class,
                        SourceComponents.SOURCE_SYNC_SERVICE_ID
                ),
                resolver -> {
                    ComponentBindings bindings = resolver.resolve(
                            RuntimeComponents.COMPONENT_BINDINGS
                    );
                    RuntimeSettings settings = resolver.resolve(
                            RuntimeComponents.RUNTIME_SETTINGS
                    );
                    SourceDescriptorReader descriptorReader =
                            new SourceDescriptorReader();

                    return new DefaultSourceSyncService(
                            new InMemorySourceRegistry(
                                    descriptorReader.read(settings)
                            ),
                            typeId -> resolver.resolve(
                                    ComponentKey.of(
                                            DocumentSourceProvider.class,
                                            typeId
                                    )
                            ),
                            resolver.resolve(
                                    ComponentKey.of(
                                            SearchService.class,
                                            bindings.requiredId(
                                                    RuntimeBindingKeys
                                                            .SEARCH_SERVICE
                                            )
                                    )
                            ),
                            new SourceDocumentNormalizer(),
                            descriptorReader.batchSize(settings)
                    );
                }
        );
    }
}
