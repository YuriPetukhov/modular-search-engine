package de.yuripetukhov.search.plugins.source.sitemap;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

final class SitemapXmlParser {

    SitemapParseResult parse(
            byte[] xml,
            URI baseUri
    ) {
        XMLInputFactory factory = XMLInputFactory.newFactory();
        setIfSupported(
                factory,
                XMLInputFactory.SUPPORT_DTD,
                false
        );
        setIfSupported(
                factory,
                "javax.xml.stream.isSupportingExternalEntities",
                false
        );

        List<SitemapEntry> pages = new ArrayList<>();
        List<URI> childSitemaps = new ArrayList<>();

        try {
            XMLStreamReader reader = factory.createXMLStreamReader(
                    new ByteArrayInputStream(xml)
            );

            try {
                String container = "";
                String location = "";
                String lastModified = "";
                int depth = 0;
                int containerDepth = -1;

                while (reader.hasNext()) {
                    int event = reader.next();

                    if (event == XMLStreamConstants.START_ELEMENT) {
                        depth++;
                        String localName = reader.getLocalName();

                        if (container.isEmpty()
                                && ("url".equals(localName)
                                || "sitemap".equals(localName))) {
                            container = localName;
                            containerDepth = depth;
                            location = "";
                            lastModified = "";
                            continue;
                        }

                        boolean directChild = !container.isEmpty()
                                && depth == containerDepth + 1;

                        if (directChild && "loc".equals(localName)) {
                            location = reader.getElementText().trim();
                            depth--;
                            continue;
                        }

                        if (directChild
                                && "lastmod".equals(localName)) {
                            lastModified = reader
                                    .getElementText()
                                    .trim();
                            depth--;
                        }

                        continue;
                    }

                    if (event == XMLStreamConstants.END_ELEMENT) {
                        String localName = reader.getLocalName();

                        if (!container.isEmpty()
                                && depth == containerDepth
                                && localName.equals(container)) {
                            addEntry(
                                    baseUri,
                                    container,
                                    location,
                                    lastModified,
                                    pages,
                                    childSitemaps
                            );
                            container = "";
                            containerDepth = -1;
                            location = "";
                            lastModified = "";
                        }

                        depth--;
                    }
                }
            } finally {
                reader.close();
            }
        } catch (XMLStreamException exception) {
            throw new IllegalArgumentException(
                    "Invalid sitemap XML: " + baseUri,
                    exception
            );
        }

        if (pages.isEmpty() && childSitemaps.isEmpty()) {
            throw new IllegalArgumentException(
                    "Sitemap does not contain <url> or <sitemap> entries: "
                            + baseUri
            );
        }

        return new SitemapParseResult(
                pages,
                childSitemaps
        );
    }

    private void addEntry(
            URI baseUri,
            String container,
            String location,
            String lastModified,
            List<SitemapEntry> pages,
            List<URI> childSitemaps
    ) {
        if (location.isBlank()) {
            return;
        }

        URI resolved = baseUri
                .resolve(location)
                .normalize();

        if ("url".equals(container)) {
            pages.add(new SitemapEntry(
                    resolved,
                    parseLastModified(lastModified),
                    lastModified
            ));
        } else {
            childSitemaps.add(resolved);
        }
    }

    private Instant parseLastModified(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        try {
            return Instant.parse(value);
        } catch (DateTimeParseException ignored) {

        }

        try {
            return OffsetDateTime.parse(value).toInstant();
        } catch (DateTimeParseException ignored) {

        }

        try {
            return LocalDate.parse(value)
                    .atStartOfDay()
                    .toInstant(ZoneOffset.UTC);
        } catch (DateTimeParseException ignored) {
            return null;
        }
    }

    private void setIfSupported(
            XMLInputFactory factory,
            String property,
            Object value
    ) {
        try {
            factory.setProperty(property, value);
        } catch (IllegalArgumentException ignored) {

        }
    }
}
