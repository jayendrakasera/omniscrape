package com.omniscrape.scraping;

import com.omniscrape.business.BusinessLead;
import com.omniscrape.ecommerce.ProductListing;
import java.util.List;

public record ExtractedPage(
        String url,
        String title,
        String description,
        List<String> headings,
        List<String> links,
        String text,
        List<BusinessLead> businessLeads,
        List<ProductListing> products
) {}
