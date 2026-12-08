CREATE TABLE scrape_job (
    id UUID PRIMARY KEY,
    module VARCHAR(32) NOT NULL,
    status VARCHAR(24) NOT NULL,
    input_url TEXT NOT NULL,
    max_pages INTEGER NOT NULL,
    results_json JSONB NOT NULL DEFAULT '[]'::jsonb,
    created_at TIMESTAMPTZ NOT NULL,
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    error_message TEXT
);
CREATE INDEX idx_scrape_job_created_at ON scrape_job (created_at DESC);
CREATE INDEX idx_scrape_job_status ON scrape_job (status);
