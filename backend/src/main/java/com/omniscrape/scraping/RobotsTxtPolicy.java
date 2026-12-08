package com.omniscrape.scraping;

import com.omniscrape.config.ScrapingProperties;
import java.io.IOException;
import java.net.URI;
import java.util.*;
import java.util.regex.Pattern;
import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.springframework.stereotype.Component;

@Component
public class RobotsTxtPolicy {
    private final ScrapingProperties properties;
    private final UrlSafetyValidator validator;
    private final RequestPacer requestPacer;

    public RobotsTxtPolicy(ScrapingProperties properties, UrlSafetyValidator validator, RequestPacer requestPacer) {
        this.properties = properties;
        this.validator = validator;
        this.requestPacer = requestPacer;
    }

    public List<Rule> loadRules(URI page) throws IOException {
        try {
            URI robots = new URI(page.getScheme(), null, page.getHost(), page.getPort(),
                    "/robots.txt", null, null);
            URI safeRobots = validator.validate(robots.toString());
            try {
                requestPacer.await(safeRobots);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IOException("Robots check was interrupted", exception);
            }
            Connection.Response response = Jsoup.connect(safeRobots.toString())
                    .userAgent(properties.userAgent())
                    .timeout((int) properties.requestTimeout().toMillis())
                    .maxBodySize(512 * 1024)
                    .followRedirects(false)
                    .ignoreHttpErrors(true)
                    .execute();

            int status = response.statusCode();
            if (status == 404 || status == 410) return List.of();
            if (status < 200 || status >= 300) {
                throw new IOException("Could not verify robots.txt (HTTP " + status + "); crawl stopped");
            }
            return parseRules(response.body());
        } catch (IllegalArgumentException ex) {
            throw new IOException("Could not validate robots.txt URL; crawl stopped", ex);
        } catch (java.net.URISyntaxException ex) {
            throw new IOException("Could not construct robots.txt URL", ex);
        }
    }

    public boolean isAllowed(URI page, List<Rule> rules) {
        String path = page.getRawPath() == null || page.getRawPath().isEmpty() ? "/" : page.getRawPath();
        if (page.getRawQuery() != null) path += "?" + page.getRawQuery();

        Rule best = null;
        int bestLength = -1;
        for (Rule rule : rules) {
            if (rule.path().isBlank() || !matches(rule.path(), path)) continue;
            int length = rule.path().replace("*", "").replace("$", "").length();
            if (length > bestLength || (length == bestLength && rule.allow())) {
                best = rule;
                bestLength = length;
            }
        }
        return best == null || best.allow();
    }

    List<Rule> parseRules(String robotsText) {
        List<Group> groups = new ArrayList<>();
        Group current = null;
        for (String rawLine : robotsText.split("\\R")) {
            String line = rawLine.split("#", 2)[0].trim();
            int colon = line.indexOf(':');
            if (colon < 0) continue;
            String directive = line.substring(0, colon).trim().toLowerCase(Locale.ROOT);
            String value = line.substring(colon + 1).trim();
            if (directive.equals("user-agent")) {
                if (current == null || current.hasRules) {
                    current = new Group();
                    groups.add(current);
                }
                current.agents.add(value.toLowerCase(Locale.ROOT));
                continue;
            }
            if (current == null) continue;
            if (directive.equals("allow") || directive.equals("disallow")) {
                current.hasRules = true;
                if (!value.isEmpty()) current.rules.add(new Rule(directive.equals("allow"), value));
            } else if (directive.equals("crawl-delay")) {
                current.hasRules = true;
            }
        }

        String productToken = properties.userAgent().split("/", 2)[0].toLowerCase(Locale.ROOT);
        List<Group> exact = groups.stream()
                .filter(group -> group.agents.stream().anyMatch(agent -> !agent.equals("*")
                        && (productToken.contains(agent) || agent.contains(productToken))))
                .toList();
        List<Group> selected = exact.isEmpty()
                ? groups.stream().filter(group -> group.agents.contains("*")).toList()
                : exact;
        return selected.stream().flatMap(group -> group.rules.stream()).toList();
    }

    private boolean matches(String rule, String path) {
        boolean endAnchored = rule.endsWith("$");
        String body = endAnchored ? rule.substring(0, rule.length() - 1) : rule;
        StringBuilder regex = new StringBuilder("^");
        for (int i = 0; i < body.length(); i++) {
            char ch = body.charAt(i);
            if (ch == '*') regex.append(".*");
            else regex.append(Pattern.quote(String.valueOf(ch)));
        }
        if (endAnchored) regex.append("$");
        else regex.append(".*");
        return path.matches(regex.toString());
    }

    public record Rule(boolean allow, String path) {}

    private static final class Group {
        private final List<String> agents = new ArrayList<>();
        private final List<Rule> rules = new ArrayList<>();
        private boolean hasRules;
    }
}
