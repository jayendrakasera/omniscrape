package com.omniscrape.website;

import com.omniscrape.config.ScrapingProperties;
import com.omniscrape.scraping.ExtractedPage;
import com.omniscrape.scraping.PageExtractor;
import com.omniscrape.scraping.RobotsTxtPolicy;
import com.omniscrape.scraping.UrlSafetyValidator;
import java.io.IOException;
import java.net.URI;
import java.util.*;
import org.springframework.stereotype.Service;

@Service
public class WebsiteCrawler {
    private final PageExtractor extractor;
    private final UrlSafetyValidator validator;
    private final RobotsTxtPolicy robotsPolicy;
    private final ScrapingProperties properties;

    public WebsiteCrawler(PageExtractor extractor, UrlSafetyValidator validator,
                          RobotsTxtPolicy robotsPolicy, ScrapingProperties properties) {
        this.extractor = extractor;
        this.validator = validator;
        this.robotsPolicy = robotsPolicy;
        this.properties = properties;
    }

    public List<ExtractedPage> crawl(String rawUrl, int requestedMaxPages) throws IOException {
        URI start = validator.validate(rawUrl);
        int pageLimit = Math.max(1, Math.min(requestedMaxPages, properties.maxPages()));
        List<RobotsTxtPolicy.Rule> rules = robotsPolicy.loadRules(start);
        if (!robotsPolicy.isAllowed(start, rules)) {
            throw new IOException("The requested path is disallowed by the site's robots.txt policy");
        }

        Queue<URI> pending = new ArrayDeque<>();
        Set<String> visited = new LinkedHashSet<>();
        List<ExtractedPage> pages = new ArrayList<>();
        pending.add(start);

        while (!pending.isEmpty() && pages.size() < pageLimit) {
            URI next = pending.remove();
            String normalized = normalize(next);
            if (!visited.add(normalized)) continue;

            ExtractedPage page = extractor.extract(next);
            pages.add(page);

            for (String link : page.links()) {
                try {
                    URI candidate = URI.create(link).normalize();
                    if (sameOrigin(start, candidate)) {
                        URI safe = validator.validate(candidate.toString());
                        String key = normalize(safe);
                        if (robotsPolicy.isAllowed(safe, rules)
                                && !visited.contains(key) && pending.size() < pageLimit * 5) {
                            pending.add(safe);
                        }
                    }
                } catch (IllegalArgumentException ignored) {
                    // Unsafe, malformed, and off-policy URLs are not followed.
                }
            }
        }
        return pages;
    }

    private boolean sameOrigin(URI left, URI right) {
        return left.getScheme().equalsIgnoreCase(right.getScheme())
                && left.getHost().equalsIgnoreCase(right.getHost())
                && effectivePort(left) == effectivePort(right);
    }

    private int effectivePort(URI uri) {
        if (uri.getPort() != -1) return uri.getPort();
        return uri.getScheme().equalsIgnoreCase("https") ? 443 : 80;
    }

    private String normalize(URI uri) {
        try {
            return new URI(uri.getScheme(), null, uri.getHost(), effectivePort(uri),
                    uri.getPath(), uri.getQuery(), null).toString();
        } catch (Exception ex) {
            return uri.toString();
        }
    }
}
