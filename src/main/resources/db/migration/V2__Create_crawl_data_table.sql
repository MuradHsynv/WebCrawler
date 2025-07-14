CREATE TABLE crawl_data (
                            id BIGSERIAL PRIMARY KEY,
                            website_id BIGINT NOT NULL REFERENCES websites(id) ON DELETE CASCADE,
                            title VARCHAR(1024) NOT NULL,
                            source_url VARCHAR(2048),
                            content TEXT,
                            content_hash VARCHAR(64) NOT NULL UNIQUE,
                            metadata TEXT,
                            is_new BOOLEAN DEFAULT true,
                            crawled_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                            expires_at TIMESTAMP
);

CREATE INDEX idx_crawl_data_website_id ON crawl_data(website_id);
CREATE INDEX idx_crawl_data_hash ON crawl_data(content_hash);
CREATE INDEX idx_crawl_data_crawled_at ON crawl_data(crawled_at);
CREATE INDEX idx_crawl_data_is_new ON crawl_data(is_new);