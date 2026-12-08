package com.omniscrape.scraping;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.omniscrape.business.BusinessLead;
import com.omniscrape.ecommerce.ProductListing;
import java.util.*;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

@Component
public class StructuredDataExtractor {
    private final ObjectMapper mapper;

    public StructuredDataExtractor(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public List<BusinessLead> businesses(Document document, String sourceUrl) {
        Map<String, BusinessLead> found = new LinkedHashMap<>();
        for (JsonNode node : schemaNodes(document)) {
            if (!hasType(node, "organization", "localbusiness", "corporation", "store",
                    "restaurant", "professionalservice", "foodestablishment", "manufacturer")) continue;
            String name = text(node.get("name"));
            if (name.isBlank()) continue;
            String website = firstNonBlank(text(node.get("url")), sourceUrl);
            String email = normalizeContact(text(node.get("email")), "mailto:");
            String phone = normalizeContact(text(node.get("telephone")), "tel:");
            String address = address(node.get("address"));
            BusinessLead lead = new BusinessLead(name, website, email, phone, address, sourceUrl);
            found.putIfAbsent(name.toLowerCase(Locale.ROOT) + "|" + website, lead);
        }

        String pageEmail = document.select("a[href^=mailto:]").stream()
                .map(e -> normalizeContact(e.attr("href"), "mailto:"))
                .filter(v -> !v.isBlank()).findFirst().orElse("");
        String pagePhone = document.select("a[href^=tel:]").stream()
                .map(e -> normalizeContact(e.attr("href"), "tel:"))
                .filter(v -> !v.isBlank()).findFirst().orElse("");
        if (found.isEmpty() && (!pageEmail.isBlank() || !pagePhone.isBlank())) {
            String name = document.title().isBlank() ? sourceUrl : document.title();
            found.put(name.toLowerCase(Locale.ROOT) + "|" + sourceUrl,
                    new BusinessLead(name, sourceUrl, pageEmail, pagePhone, "", sourceUrl));
        } else if (!found.isEmpty() && (!pageEmail.isBlank() || !pagePhone.isBlank())) {
            found.replaceAll((key, lead) -> new BusinessLead(
                    lead.name(), lead.website(),
                    lead.email().isBlank() ? pageEmail : lead.email(),
                    lead.telephone().isBlank() ? pagePhone : lead.telephone(),
                    lead.address(), lead.sourceUrl()));
        }
        return List.copyOf(found.values());
    }

    public List<ProductListing> products(Document document, String sourceUrl) {
        Map<String, ProductListing> found = new LinkedHashMap<>();
        for (JsonNode node : schemaNodes(document)) {
            if (!hasType(node, "product", "productgroup")) continue;
            String name = text(node.get("name"));
            if (name.isBlank()) continue;
            JsonNode offer = first(node.get("offers"));
            JsonNode rating = node.get("aggregateRating");
            String productUrl = firstNonBlank(text(node.get("url")), sourceUrl);
            String image = text(first(node.get("image")));
            ProductListing product = new ProductListing(
                    name,
                    text(node.get("description")),
                    productUrl,
                    image,
                    text(offer.get("price")),
                    text(offer.get("priceCurrency")),
                    lastPathSegment(text(offer.get("availability"))),
                    text(rating.get("ratingValue")),
                    firstNonBlank(text(rating.get("reviewCount")), text(rating.get("ratingCount"))),
                    sourceUrl
            );
            found.putIfAbsent(name.toLowerCase(Locale.ROOT) + "|" + productUrl, product);
        }
        return List.copyOf(found.values());
    }

    private List<JsonNode> schemaNodes(Document document) {
        List<JsonNode> nodes = new ArrayList<>();
        for (Element script : document.select("script[type=\"application/ld+json\"]")) {
            String json = script.data().isBlank() ? script.html() : script.data();
            try {
                collect(mapper.readTree(json), nodes);
            } catch (Exception ignored) {
                // Invalid JSON-LD blocks are skipped; one malformed block must not stop extraction.
            }
        }
        return nodes;
    }

    private void collect(JsonNode node, List<JsonNode> found) {
        if (node == null) return;
        if (node.isArray()) {
            node.forEach(child -> collect(child, found));
        } else if (node.isObject()) {
            if (node.has("@type")) found.add(node);
            node.elements().forEachRemaining(child -> collect(child, found));
        }
    }

    private boolean hasType(JsonNode node, String... expected) {
        JsonNode type = node.get("@type");
        if (type == null) return false;
        List<String> actual = new ArrayList<>();
        if (type.isArray()) type.forEach(item -> actual.add(item.asText("").toLowerCase(Locale.ROOT)));
        else actual.add(type.asText("").toLowerCase(Locale.ROOT));
        for (String candidate : actual) {
            String simple = candidate.substring(candidate.lastIndexOf('/') + 1);
            for (String wanted : expected) if (simple.equals(wanted)) return true;
        }
        return false;
    }

    private String address(JsonNode value) {
        if (value == null || value.isNull()) return "";
        if (value.isTextual()) return value.asText();
        JsonNode country = value.get("addressCountry");
        String countryName = text(country);
        if (countryName.isBlank() && country != null) countryName = text(country.get("name"));
        return String.join(", ", List.of(
                text(value.get("streetAddress")),
                text(value.get("addressLocality")),
                text(value.get("addressRegion")),
                text(value.get("postalCode")),
                countryName
        ).stream().filter(part -> !part.isBlank()).toList());
    }

    private JsonNode first(JsonNode node) {
        if (node == null || node.isNull()) return mapper.getNodeFactory().nullNode();
        return node.isArray() ? (node.isEmpty() ? mapper.getNodeFactory().nullNode() : node.get(0)) : node;
    }

    private String text(JsonNode node) {
        if (node == null || node.isNull()) return "";
        if (node.isValueNode()) return node.asText("");
        if (node.isObject() && node.has("@id")) return node.get("@id").asText("");
        return "";
    }

    private String normalizeContact(String value, String prefix) {
        if (value == null) return "";
        String normalized = value.trim();
        return normalized.regionMatches(true, 0, prefix, 0, prefix.length())
                ? normalized.substring(prefix.length()) : normalized;
    }

    private String firstNonBlank(String... values) {
        for (String value : values) if (value != null && !value.isBlank()) return value;
        return "";
    }

    private String lastPathSegment(String value) {
        if (value == null || value.isBlank()) return "";
        int index = value.lastIndexOf('/');
        return index >= 0 ? value.substring(index + 1) : value;
    }
}
