package com.omniscrape.scraping;

import static org.junit.jupiter.api.Assertions.*;
import com.omniscrape.config.ScrapingProperties;
import java.net.URI;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class RobotsTxtPolicyTest {
    private final RobotsTxtPolicy policy = new RobotsTxtPolicy(
            new ScrapingProperties(Duration.ofSeconds(5), 1024, 10, "OmniScrapeBot/0.1"),
            new UrlSafetyValidator(),
            new RequestPacer()
    );

    @Test
    void longestMatchingRuleWinsAndAllowWinsTies() {
        var rules = policy.parseRules("""
                User-agent: *
                Disallow: /private
                Allow: /private/public
                """);

        assertFalse(policy.isAllowed(URI.create("https://example.com/private/page"), rules));
        assertTrue(policy.isAllowed(URI.create("https://example.com/private/public/page"), rules));
        assertTrue(policy.isAllowed(URI.create("https://example.com/about"), rules));
    }

    @Test
    void specificUserAgentGroupOverridesWildcardGroup() {
        var rules = policy.parseRules("""
                User-agent: *
                Disallow: /
                User-agent: OmniScrapeBot
                Allow: /
                """);

        assertTrue(policy.isAllowed(URI.create("https://example.com/page"), rules));
    }

    @Test
    void emptyDisallowDoesNotBlockAnyPath() {
        var rules = policy.parseRules("""
                User-agent: *
                Disallow:
                """);

        assertTrue(policy.isAllowed(URI.create("https://example.com/page"), rules));
    }
}
