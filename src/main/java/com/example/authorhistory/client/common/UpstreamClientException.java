package com.example.authorhistory.client.common;

/** Raised when an upstream jsonmock call fails (HTTP error, timeout, I/O or unreadable body). */
public class UpstreamClientException extends RuntimeException {

    public UpstreamClientException(String message, Throwable cause) {
        super(message, cause);
    }

    public UpstreamClientException(String message) {
        super(message);
    }
}
