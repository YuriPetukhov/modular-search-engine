package de.yuripetukhov.search.plugins.source.sitemap;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;

final class SitemapHtmlDocumentParser {

    ParsedHtmlDocument parse(
            byte[] body,
            URI uri,
            SitemapSourceSettings settings
    ) {
        try {
            Document document = Jsoup.parse(
                    new ByteArrayInputStream(body),
                    null,
                    uri.toString()
            );

            if (!settings.removeSelectors().isBlank()) {
                document.select(settings.removeSelectors()).remove();
            }

            Element contentElement = contentElement(
                    document,
                    settings.contentSelector()
            );
            String content = contentElement == null
                    ? ""
                    : contentElement.text().trim();

            if (content.isBlank()) {
                throw new IllegalArgumentException(
                        "HTML page does not contain searchable text: "
                                + uri
                );
            }

            String title = document.title().trim();

            if (title.isBlank()) {
                Element heading = document.selectFirst("h1");
                title = heading == null
                        ? ""
                        : heading.text().trim();
            }

            return new ParsedHtmlDocument(
                    title,
                    content
            );
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Failed to parse HTML page: " + uri,
                    exception
            );
        }
    }

    private Element contentElement(
            Document document,
            String configuredSelector
    ) {
        if (!configuredSelector.isBlank()) {
            Element selected = document.selectFirst(
                    configuredSelector
            );

            if (selected == null) {
                throw new IllegalArgumentException(
                        "HTML content selector did not match: "
                                + configuredSelector
                );
            }

            return selected;
        }

        Element main = document.selectFirst("main");
        if (main != null) {
            return main;
        }

        Element article = document.selectFirst("article");
        if (article != null) {
            return article;
        }

        return document.body();
    }
}
