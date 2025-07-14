package com.webcrawler.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;

@Configuration
@Slf4j
public class SeleniumConfig {

    @PostConstruct
    public void setupSelenium() {
        String chromeDriverPath = System.getProperty("webdriver.chrome.driver");
        if (chromeDriverPath == null) {
            log.info("Chrome driver path not set. Make sure ChromeDriver is in PATH or set webdriver.chrome.driver property");
        } else {
            log.info("Using Chrome driver at: {}", chromeDriverPath);
        }
    }
}