package com.webcrawler.exception;

public class CrawlingException extends RuntimeException {
    public CrawlingException(String message, Throwable cause) {
        super(message, cause);
    }
}
