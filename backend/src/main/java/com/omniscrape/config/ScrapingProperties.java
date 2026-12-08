package com.omniscrape.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "omniscrape.scraping")
public record ScrapingProperties(
        Duration requestTimeout,
        int maxResponseBytes,
        int maxPages,
        String userAgent
) {}
