package com.omniscrape.discovery;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Component
public class GooglePlacesProvider implements BusinessDiscoveryProvider {
    private static final String FIELD_MASK = String.join(",",
            "places.id",
            "places.displayName",
            "places.formattedAddress",
            "places.primaryType",
            "places.types",
            "places.websiteUri",
            "places.nationalPhoneNumber",
            "places.rating",
            "places.userRatingCount",
            "places.googleMapsUri",
            "places.location"
    );

    private final RestClient client;
    private final GooglePlacesProperties properties;

    public GooglePlacesProvider(RestClient.Builder builder, GooglePlacesProperties properties) {
        this.client = builder.baseUrl(
                properties.baseUrl() == null || properties.baseUrl().isBlank()
                        ? "https://places.googleapis.com/v1"
                        : properties.baseUrl()
        ).build();
        this.properties = properties;
    }

    @Override
    public String providerName() {
        return "Google Places API (New)";
    }

    @Override
    public boolean isConfigured() {
        return properties.configured();
    }

    @Override
    public List<BusinessDiscoveryResult> search(String query, int maxResults) {
        if (!isConfigured()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Business Discovery is not configured. Set GOOGLE_PLACES_ENABLED=true and GOOGLE_MAPS_API_KEY.");
        }

        try {
            JsonNode response = client.post()
                    .uri("/places:searchText")
                    .header("X-Goog-Api-Key", properties.apiKey())
                    .header("X-Goog-FieldMask", FIELD_MASK)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(java.util.Map.of(
                            "textQuery", query,
                            "maxResultCount", maxResults,
                            "languageCode", "en"
                    ))
                    .retrieve()
                    .body(JsonNode.class);

            List<BusinessDiscoveryResult> results = new ArrayList<>();
            JsonNode places = response == null ? null : response.path("places");
            if (places != null && places.isArray()) {
                for (JsonNode place : places) {
                    JsonNode displayName = place.path("displayName");
                    JsonNode location = place.path("location");
                    List<String> types = new ArrayList<>();
                    JsonNode typeNodes = place.path("types");
                    if (typeNodes.isArray()) {
                        typeNodes.forEach(type -> types.add(type.asText()));
                    }

                    results.add(new BusinessDiscoveryResult(
                            text(place, "id"),
                            displayName.path("text").asText(null),
                            text(place, "formattedAddress"),
                            text(place, "primaryType"),
                            List.copyOf(types),
                            text(place, "websiteUri"),
                            text(place, "nationalPhoneNumber"),
                            decimal(place, "rating"),
                            integer(place, "userRatingCount"),
                            text(place, "googleMapsUri"),
                            decimal(location, "latitude"),
                            decimal(location, "longitude")
                    ));
                }
            }
            return List.copyOf(results);
        } catch (RestClientResponseException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Google Places request failed (HTTP " + exception.getStatusCode().value()
                            + "). Check API enablement, key restrictions and billing.", exception);
        }
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isMissingNode() || value.isNull() || value.asText().isBlank()
                ? null : value.asText();
    }

    private static Double decimal(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isNumber() ? value.doubleValue() : null;
    }

    private static Integer integer(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isIntegralNumber() ? value.intValue() : null;
    }
}
