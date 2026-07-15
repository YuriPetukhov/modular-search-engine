package de.yuripetukhov.search.core.source;

import de.yuripetukhov.search.spi.source.DocumentSourceProvider;

@FunctionalInterface
public interface DocumentSourceProviderResolver {

    DocumentSourceProvider resolve(String typeId);
}
