package com.omniscrape.scraping;

import com.omniscrape.config.ScrapingProperties;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

@Component
public class PageExtractor {
    private final ScrapingProperties properties;
    private final UrlSafetyValidator validator;
    private final StructuredDataExtractor structuredDataExtractor;

    public PageExtractor(ScrapingProperties properties, UrlSafetyValidator validator,
                         StructuredDataExtractor structuredDataExtractor) {
        this.properties = properties;
        this.validator = validator;
        this.structuredDataExtractor = structuredDataExtractor;
    }

    public ExtractedPage extract(URI requested) throws IOException {
        URI current = validator.validate(requested.toString());
        for (int redirects = 0; redirects <= 3; redirects++) {
            Connection.Response response = Jsoup.connect(current.toString())
                    .userAgent(properties.userAgent())
                    .timeout((int) properties.requestTimeout().toMillis())
                    .maxBodySize(properties.maxResponseBytes())
                    .followRedirects(false)
                    .ignoreHttpErrors(true)
                    .execute();

            int status = response.statusCode();
            if (status >= 300 && status < 400) {
                String location = response.header("Location");
                if (location == null || location.isBlank()) {
                    throw new IOException("Redirect response did not include a Location header");
                }
                current = validator.validate(current.resolve(location).toString());
                continue;
            }
            if (status < 200 || status >= 300) throw new IOException("Target returned HTTP " + status);
            String contentType = response.contentType();
            if (contentType == null || !contentType.toLowerCase().contains("text/html")) {
                throw new IOException("Target did not return HTML content");
            }

            Document document = response.parse();
            // Extract JSON-LD before removing script elements from the readable text.
            var businessLeads = structuredDataExtractor.businesses(document, current.toString());
            var products = structuredDataExtractor.products(document, current.toString());
            document.select("script,style,noscript,svg").remove();

            List<String> headings = document.select("h1,h2,h3").eachText().stream().limit(50).toList();
            List<String> links = document.select("a[href]").stream()
                    .map(element -> element.absUrl("href"))
                    .filter(value -> value.startsWith("http://") || value.startsWith("https://"))
                    .distinct().limit(100).toList();
            String text = document.body() == null ? "" : document.body().text();
            if (text.length() > 30_000) text = text.substring(0, 30_000);
            Element meta = document.selectFirst("meta[name=description]");
            return new ExtractedPage(current.toString(), document.title(),
                    meta == null ? "" : meta.attr("content"), headings, links, text,
                    businessLeads, products);
        }
        throw new IOException("Too many redirects");
    }
}
