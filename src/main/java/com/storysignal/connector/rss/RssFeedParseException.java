package com.storysignal.connector.rss;

public class RssFeedParseException extends RuntimeException {

    public RssFeedParseException(String sourceName, Throwable cause) {
        super("Failed to parse RSS feed for source: " + sourceName, cause);
    }
}
