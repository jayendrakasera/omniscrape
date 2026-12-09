package com.omniscrape.discovery;

import java.util.List;

public record BusinessDiscoveryResult(
        String placeId,
        String name,
        String address,
        String primaryType,
        List<String> types,
        String website,
        String telephone,
        Double rating,
        Integer userRatingCount,
        String googleMapsUrl,
        Double latitude,
        Double longitude
) {}
