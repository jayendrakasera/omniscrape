package com.omniscrape.job;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.omniscrape.website.WebsiteCrawler;
import java.util.UUID;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class ScrapeWorker {
    private final ScrapeJobRepository jobs;
    private final WebsiteCrawler crawler;
    private final ObjectMapper mapper;

    public ScrapeWorker(ScrapeJobRepository jobs, WebsiteCrawler crawler, ObjectMapper mapper) {
        this.jobs = jobs;
        this.crawler = crawler;
        this.mapper = mapper;
    }

    @Async("scrapeExecutor")
    public void process(UUID jobId) {
        ScrapeJob job = jobs.findById(jobId).orElse(null);
        if (job == null) return;
        try {
            job.markRunning();
            jobs.save(job);
            var pages = crawler.crawl(job.getInputUrl(), job.getMaxPages());
            job.complete(mapper.valueToTree(pages));
        } catch (Exception exception) {
            job.fail(exception.getMessage());
        }
        jobs.save(job);
    }
}
