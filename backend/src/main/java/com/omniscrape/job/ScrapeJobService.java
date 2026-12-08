package com.omniscrape.job;

import com.omniscrape.scraping.UrlSafetyValidator;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class ScrapeJobService {
    private static final Set<String> MODULES = Set.of("WEBSITE", "BUSINESS", "ECOMMERCE");
    private final ScrapeJobRepository jobs;
    private final ScrapeWorker worker;
    private final UrlSafetyValidator urlSafetyValidator;

    public ScrapeJobService(ScrapeJobRepository jobs, ScrapeWorker worker,
                            UrlSafetyValidator urlSafetyValidator) {
        this.jobs = jobs;
        this.worker = worker;
        this.urlSafetyValidator = urlSafetyValidator;
    }

    public ScrapeJob createJob(String module, String rawUrl, int maxPages) {
        if (!MODULES.contains(module)) throw new IllegalArgumentException("Unsupported extraction module");
        String safeUrl = urlSafetyValidator.validate(rawUrl).toString();
        // Repository save commits before the asynchronous worker loads the new row.
        ScrapeJob job = jobs.save(new ScrapeJob(UUID.randomUUID(), module, safeUrl, maxPages));
        worker.process(job.getId());
        return job;
    }

    public ScrapeJob get(UUID id) {
        return jobs.findById(id).orElseThrow(() -> new IllegalArgumentException("Job not found"));
    }
}
