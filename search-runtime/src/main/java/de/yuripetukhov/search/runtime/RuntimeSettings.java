package de.yuripetukhov.search.runtime;

import java.util.Map;

public interface RuntimeSettings {

    String required(String key);

    String optional(String key, String defaultValue);

    boolean booleanValue(String key, boolean defaultValue);

    Map<String, String> snapshot();
}
