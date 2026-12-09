package com.omniscrape.discovery;

import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class BusinessDiscoveryService {
    private final BusinessDiscoveryProvider provider;

    public BusinessDiscoveryService(BusinessDiscoveryProvider provider) {
        this.provider = provider;
    }

    public DiscoveryResponse search(String query, int maxResults) {
        List<BusinessDiscoveryResult> results = provider.search(query.trim(), maxResults);
        return new DiscoveryResponse(query.trim(), provider.providerName(), results.size(), results);
    }

    public DiscoveryStatus status() {
        return new DiscoveryStatus(provider.providerName(), provider.isConfigured());
    }

    public record DiscoveryResponse(
            String query,
            String provider,
            int resultCount,
            List<BusinessDiscoveryResult> results
    ) {}

    public record DiscoveryStatus(String provider, boolean configured) {}
}
