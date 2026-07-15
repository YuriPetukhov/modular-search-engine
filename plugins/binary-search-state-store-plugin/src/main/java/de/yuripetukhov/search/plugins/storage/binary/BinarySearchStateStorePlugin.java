package de.yuripetukhov.search.plugins.storage.binary;

import de.yuripetukhov.search.runtime.RuntimeComponents;
import de.yuripetukhov.search.runtime.RuntimeSettingKeys;
import de.yuripetukhov.search.runtime.RuntimeSettings;
import de.yuripetukhov.search.spi.plugin.Plugin;
import de.yuripetukhov.search.spi.plugin.PluginRegistrar;
import de.yuripetukhov.search.spi.storage.SearchStateStore;

import java.nio.file.Path;

public final class BinarySearchStateStorePlugin
        implements Plugin {

    @Override
    public void register(PluginRegistrar registrar) {
        registrar.register(
                SearchStateStore.class,
                "binary-snapshot",
                resolver -> {
                    RuntimeSettings settings =
                            resolver.resolve(
                                    RuntimeSettings.class,
                                    RuntimeComponents
                                            .RUNTIME_SETTINGS_ID
                            );

                    return new BinarySearchStateStore(
                            Path.of(
                                    settings.required(
                                            RuntimeSettingKeys
                                                    .STORAGE_PATH
                                    )
                            ),
                            readLimits(settings)
                    );
                }
        );
    }

    private BinaryStorageLimits readLimits(
            RuntimeSettings settings
    ) {
        BinaryStorageLimits defaults =
                BinaryStorageLimits.defaults();

        return new BinaryStorageLimits(
                intSetting(
                        settings,
                        RuntimeSettingKeys
                                .STORAGE_BINARY_MAX_DOCUMENTS,
                        defaults.maxDocuments()
                ),
                intSetting(
                        settings,
                        RuntimeSettingKeys
                                .STORAGE_BINARY_MAX_TERMS_PER_DOCUMENT,
                        defaults.maxTermsPerDocument()
                ),
                intSetting(
                        settings,
                        RuntimeSettingKeys
                                .STORAGE_BINARY_MAX_STRING_BYTES,
                        defaults.maxStringBytes()
                )
        );
    }

    private int intSetting(
            RuntimeSettings settings,
            String key,
            int defaultValue
    ) {
        String value = settings.optional(
                key,
                Integer.toString(defaultValue)
        );

        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            throw new IllegalStateException(
                    "Runtime setting must be an integer: "
                            + key
                            + "="
                            + value,
                    exception
            );
        }
    }
}
