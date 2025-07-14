CREATE TABLE crawl_jobs (
                            id BIGSERIAL PRIMARY KEY,
                            website_id BIGINT NOT NULL REFERENCES websites(id) ON DELETE CASCADE,
                            status VARCHAR(50) NOT NULL DEFAULT 'PENDING',
                            started_at TIMESTAMP,
                            completed_at TIMESTAMP,
                            items_found INTEGER DEFAULT 0,
                            new_items INTEGER DEFAULT 0,
                            error_message TEXT,
                            execution_time_ms BIGINT,
                            created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                            updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_crawl_jobs_website_id ON crawl_jobs(website_id);
CREATE INDEX idx_crawl_jobs_status ON crawl_jobs(status);
CREATE INDEX idx_crawl_jobs_created_at ON crawl_jobs(created_at);