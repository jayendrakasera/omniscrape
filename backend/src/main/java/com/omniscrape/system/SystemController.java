package com.omniscrape.system;

import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SystemController {
    @GetMapping("/api/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "omniscrape-api");
    }

    @GetMapping("/api/v1/modules")
    public List<Map<String, String>> modules() {
        return List.of(
                Map.of("id", "website", "name", "Website crawler", "status", "AVAILABLE"),
                Map.of("id", "business", "name", "Business lead extraction", "status", "AVAILABLE_SCHEMA_ORG"),
                Map.of("id", "discovery", "name", "Business discovery", "status", "OPTIONAL_GOOGLE_PLACES"),
                Map.of("id", "ecommerce", "name", "E-commerce product extraction", "status", "AVAILABLE_SCHEMA_ORG"),
                Map.of("id", "ai", "name", "AI data extraction", "status", "OPTIONAL_NOT_CONFIGURED")
        );
    }
}
