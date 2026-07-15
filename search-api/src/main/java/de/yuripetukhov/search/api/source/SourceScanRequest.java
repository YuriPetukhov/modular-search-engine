package de.yuripetukhov.search.api.source;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public record SourceScanRequest(
        Map<String, String> parameters
) {

    public SourceScanRequest {
        Objects.requireNonNull(
                parameters,
                "Scan parameters must not be null"
        );
        parameters = Map.copyOf(
                new LinkedHashMap<>(parameters)
        );
    }

    public static SourceScanRequest fullScan() {
        return new SourceScanRequest(Map.of());
    }
}
