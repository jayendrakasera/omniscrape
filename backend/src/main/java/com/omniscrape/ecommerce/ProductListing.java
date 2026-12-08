package com.omniscrape.ecommerce;

public record ProductListing(
        String name,
        String description,
        String productUrl,
        String imageUrl,
        String price,
        String currency,
        String availability,
        String rating,
        String reviewCount,
        String sourceUrl
) {}
