package com.omniscrape.discovery;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/discovery")
@Validated
public class BusinessDiscoveryController {
    private final BusinessDiscoveryService service;

    public BusinessDiscoveryController(BusinessDiscoveryService service) {
        this.service = service;
    }

    @GetMapping("/status")
    public BusinessDiscoveryService.DiscoveryStatus status() {
        return service.status();
    }

    @PostMapping("/businesses")
    @ResponseStatus(HttpStatus.OK)
    public BusinessDiscoveryService.DiscoveryResponse search(
            @Valid @RequestBody DiscoveryRequest request
    ) {
        return service.search(request.query(), request.maxResults());
    }

    public record DiscoveryRequest(
            @NotBlank @Size(min = 3, max = 200) String query,
            @Min(1) @Max(20) int maxResults
    ) {}
}
