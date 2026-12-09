package com.omniscrape.discovery;

import java.util.List;

public interface BusinessDiscoveryProvider {
    String providerName();
    boolean isConfigured();
    List<BusinessDiscoveryResult> search(String query, int maxResults);
}
