package com.omniscrape.discovery;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "omniscrape.discovery.google-places")
public record GooglePlacesProperties(
        boolean enabled,
        String apiKey,
        String baseUrl
) {
    public boolean configured() {
        return enabled && apiKey != null && !apiKey.isBlank();
    }
}
