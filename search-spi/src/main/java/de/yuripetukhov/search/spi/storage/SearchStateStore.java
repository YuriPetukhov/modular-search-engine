package de.yuripetukhov.search.spi.storage;

import de.yuripetukhov.search.api.storage.SearchStateSnapshot;

public interface SearchStateStore {

    SearchStateSnapshot load();

    void save(SearchStateSnapshot snapshot);

    String location();
}
