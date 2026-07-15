package de.yuripetukhov.search.api.source;

public sealed interface SourceScanItem
        permits SourceDocumentItem, SourceErrorItem {
}
