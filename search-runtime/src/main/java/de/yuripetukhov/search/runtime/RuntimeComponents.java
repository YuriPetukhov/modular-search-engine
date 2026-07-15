package de.yuripetukhov.search.runtime;

import de.yuripetukhov.search.container.api.ComponentKey;

public final class RuntimeComponents {

    public static final String COMPONENT_BINDINGS_ID =
            "runtime-component-bindings";

    public static final ComponentKey<ComponentBindings>
            COMPONENT_BINDINGS = ComponentKey.of(
                    ComponentBindings.class,
                    COMPONENT_BINDINGS_ID
            );

    public static final String RUNTIME_SETTINGS_ID =
            "runtime-settings";

    public static final ComponentKey<RuntimeSettings>
            RUNTIME_SETTINGS = ComponentKey.of(
                    RuntimeSettings.class,
                    RUNTIME_SETTINGS_ID
            );

    private RuntimeComponents() {
    }
}
