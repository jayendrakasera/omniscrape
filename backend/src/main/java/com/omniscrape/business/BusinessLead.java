package com.omniscrape.business;

public record BusinessLead(
        String name,
        String website,
        String email,
        String telephone,
        String address,
        String sourceUrl
) {}
