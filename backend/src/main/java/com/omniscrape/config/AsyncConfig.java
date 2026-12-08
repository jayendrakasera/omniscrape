package com.omniscrape.config;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

@Configuration
@EnableAsync
public class AsyncConfig {
    @Bean(name = "scrapeExecutor", destroyMethod = "close")
    public Executor scrapeExecutor() {
        return Executors.newFixedThreadPool(3,
                Thread.ofPlatform().name("omniscrape-worker-", 0).factory());
    }
}
