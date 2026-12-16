package com.example.authorhistory.config;

import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Connection settings for the upstream jsonmock API, bound from {@code author-history.jsonmock.*}.
 *
 * @param baseUrl        root URL of the upstream API, e.g. {@code https://jsonmock.hackerrank.com}
 * @param connectTimeout maximum time to establish a TCP connection
 * @param readTimeout    maximum time to wait for a response
 */
@Validated
@ConfigurationProperties("author-history.jsonmock")
public record JsonMockProperties(
        @NotNull URI baseUrl,
        @NotNull Duration connectTimeout,
        @NotNull Duration readTimeout) {
}
