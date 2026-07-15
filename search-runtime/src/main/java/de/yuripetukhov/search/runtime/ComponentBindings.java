package de.yuripetukhov.search.runtime;

import java.util.Map;

public interface ComponentBindings {

    String requiredId(String bindingKey);

    Map<String, String> snapshot();
}
