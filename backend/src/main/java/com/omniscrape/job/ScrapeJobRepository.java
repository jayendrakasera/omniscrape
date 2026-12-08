package com.omniscrape.job;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScrapeJobRepository extends JpaRepository<ScrapeJob, UUID> {}
