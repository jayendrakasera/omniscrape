package com.omniscrape.scraping;

import java.util.List;

public record ExtractedPage(
        String url,
        String title,
        String description,
        List<String> headings,
        List<String> links,
        String text
) {}
