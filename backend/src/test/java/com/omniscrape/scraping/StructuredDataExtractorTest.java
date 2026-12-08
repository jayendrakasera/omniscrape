package com.omniscrape.scraping;

import static org.junit.jupiter.api.Assertions.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.jsoup.Jsoup;
import org.junit.jupiter.api.Test;

class StructuredDataExtractorTest {
    private final StructuredDataExtractor extractor = new StructuredDataExtractor(new ObjectMapper());

    @Test
    void extractsOrganizationContactDetails() {
        var document = Jsoup.parse("""
                <html><head><title>Northwind</title>
                <script type="application/ld+json">
                {
                  "@context":"https://schema.org",
                  "@type":"Organization",
                  "name":"Northwind Works",
                  "url":"https://northwind.example",
                  "email":"hello@northwind.example",
                  "telephone":"+91-1234567890",
                  "address":{"@type":"PostalAddress","streetAddress":"12 Market Road","addressLocality":"Indore"}
                }
                </script></head><body></body></html>
                """, "https://northwind.example");
        var leads = extractor.businesses(document, "https://northwind.example");

        assertEquals(1, leads.size());
        assertEquals("Northwind Works", leads.getFirst().name());
        assertEquals("hello@northwind.example", leads.getFirst().email());
        assertTrue(leads.getFirst().address().contains("Indore"));
    }

    @Test
    void extractsProductOfferAndRating() {
        var document = Jsoup.parse("""
                <html><head>
                <script type="application/ld+json">
                {
                  "@context":"https://schema.org",
                  "@type":"Product",
                  "name":"Field Notebook",
                  "description":"A recycled paper notebook",
                  "image":["https://shop.example/notebook.jpg"],
                  "offers":{"@type":"Offer","price":"499","priceCurrency":"INR","availability":"https://schema.org/InStock"},
                  "aggregateRating":{"@type":"AggregateRating","ratingValue":"4.7","reviewCount":"26"}
                }
                </script></head><body></body></html>
                """, "https://shop.example/notebook");
        var products = extractor.products(document, "https://shop.example/notebook");

        assertEquals(1, products.size());
        assertEquals("Field Notebook", products.getFirst().name());
        assertEquals("499", products.getFirst().price());
        assertEquals("INR", products.getFirst().currency());
        assertEquals("InStock", products.getFirst().availability());
        assertEquals("4.7", products.getFirst().rating());
    }
}
