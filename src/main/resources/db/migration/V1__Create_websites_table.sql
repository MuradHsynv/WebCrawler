CREATE TABLE websites (
                          id BIGSERIAL PRIMARY KEY,
                          url VARCHAR(2048) NOT NULL UNIQUE,
                          name VARCHAR(255) NOT NULL,
                          css_selector VARCHAR(1024) NOT NULL,
                          crawl_interval_seconds INTEGER NOT NULL DEFAULT 300,
                          status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
                          last_crawl_time TIMESTAMP,
                          last_success_time TIMESTAMP,
                          failure_count INTEGER DEFAULT 0,
                          user_agent VARCHAR(512),
                          headers TEXT,
                          created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                          updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_websites_status ON websites(status);
CREATE INDEX idx_websites_last_crawl ON websites(last_crawl_time);
CREATE INDEX idx_websites_url ON websites(url);