package com.example.authorhistory.client.common;

import java.util.Map;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Loads one page from a jsonmock endpoint filtered by a single query parameter, e.g.
 * {@code GET /api/articles?author={value}&page={page}}.
 *
 * <p>Shared by every client so URL building, encoding and error translation live in one place.
 * Values are passed as URI variables, so they are fully percent-encoded.
 */
public final class JsonMockPageLoader<T> {

    private final RestClient restClient;
    private final String path;
    private final String filterParam;
    private final ParameterizedTypeReference<PageResponse<T>> responseType;

    public JsonMockPageLoader(RestClient restClient, String path, String filterParam,
                              ParameterizedTypeReference<PageResponse<T>> responseType) {
        this.restClient = restClient;
        this.path = path;
        this.filterParam = filterParam;
        this.responseType = responseType;
    }

    /**
     * @param filterValue value of the filter query parameter (not yet encoded)
     * @param page        1-based page number
     * @return the page, never {@code null}
     * @throws UpstreamClientException if the call fails or the body is empty
     */
    public PageResponse<T> load(String filterValue, int page) {
        PageResponse<T> response;
        try {
            response = restClient.get()
                    .uri(uri -> uri.path(path)
                            .queryParam(filterParam, "{value}")
                            .queryParam("page", "{page}")
                            .build(Map.of("value", filterValue, "page", page)))
                    .retrieve()
                    .body(responseType);
        } catch (RestClientException ex) {
            throw new UpstreamClientException(
                    "Call to %s (page %d) failed: %s".formatted(path, page, ex.getMessage()), ex);
        }
        if (response == null) {
            throw new UpstreamClientException("Empty response from %s (page %d)".formatted(path, page));
        }
        return response;
    }
}
