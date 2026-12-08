package com.omniscrape.job;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "scrape_job")
public class ScrapeJob {
    @Id private UUID id;
    @Column(nullable = false, length = 32) private String module;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24) private JobStatus status;
    @Column(name = "input_url", nullable = false, columnDefinition = "text") private String inputUrl;
    @Column(name = "max_pages", nullable = false) private int maxPages;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "results_json", nullable = false, columnDefinition = "jsonb")
    private JsonNode resultsJson = JsonNodeFactory.instance.arrayNode();
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "started_at") private Instant startedAt;
    @Column(name = "completed_at") private Instant completedAt;
    @Column(name = "error_message", columnDefinition = "text") private String errorMessage;

    protected ScrapeJob() {}

    public ScrapeJob(UUID id, String module, String inputUrl, int maxPages) {
        this.id = id;
        this.module = module;
        this.inputUrl = inputUrl;
        this.maxPages = maxPages;
        this.status = JobStatus.QUEUED;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getModule() { return module; }
    public JobStatus getStatus() { return status; }
    public String getInputUrl() { return inputUrl; }
    public int getMaxPages() { return maxPages; }
    public JsonNode getResultsJson() { return resultsJson; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getCompletedAt() { return completedAt; }
    public String getErrorMessage() { return errorMessage; }

    public void markRunning() { status = JobStatus.RUNNING; startedAt = Instant.now(); errorMessage = null; }
    public void complete(JsonNode results) {
        resultsJson = results == null ? JsonNodeFactory.instance.arrayNode() : results;
        status = JobStatus.COMPLETED;
        completedAt = Instant.now();
    }
    public void fail(String message) {
        status = JobStatus.FAILED;
        completedAt = Instant.now();
        errorMessage = message == null ? "Scrape failed" : message.substring(0, Math.min(message.length(), 500));
    }
}