package com.omniscrape.job;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/jobs")
public class JobController {
    private final ScrapeJobService service;

    public JobController(ScrapeJobService service) {
        this.service = service;
    }

    @PostMapping("/website")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public JobResponse createWebsite(@Valid @RequestBody CreateJobRequest request) {
        return JobResponse.from(service.createJob("WEBSITE", request.url(), request.maxPages()));
    }

    @PostMapping("/business")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public JobResponse createBusiness(@Valid @RequestBody CreateJobRequest request) {
        return JobResponse.from(service.createJob("BUSINESS", request.url(), request.maxPages()));
    }

    @PostMapping("/ecommerce")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public JobResponse createEcommerce(@Valid @RequestBody CreateJobRequest request) {
        return JobResponse.from(service.createJob("ECOMMERCE", request.url(), request.maxPages()));
    }

    @GetMapping("/{id}")
    public JobResponse get(@PathVariable UUID id) {
        return JobResponse.from(service.get(id));
    }

    @GetMapping("/{id}/results")
    public JsonNode results(@PathVariable UUID id) {
        return service.get(id).getResultsJson();
    }

    public record CreateJobRequest(
            @NotBlank String url,
            @Min(1) @Max(10) int maxPages
    ) {}

    public record JobResponse(
            UUID id, String module, JobStatus status, String inputUrl, int maxPages,
            Instant createdAt, Instant startedAt, Instant completedAt, String errorMessage
    ) {
        static JobResponse from(ScrapeJob job) {
            return new JobResponse(job.getId(), job.getModule(), job.getStatus(), job.getInputUrl(),
                    job.getMaxPages(), job.getCreatedAt(), job.getStartedAt(),
                    job.getCompletedAt(), job.getErrorMessage());
        }
    }
}
