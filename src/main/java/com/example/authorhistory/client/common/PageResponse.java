package com.example.authorhistory.client.common;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Generic envelope returned by every jsonmock endpoint.
 *
 * @param page       the current page (1-based)
 * @param perPage    maximum number of results per page
 * @param total      total number of records in the search result
 * @param totalPages total number of pages that must be queried to get all results
 * @param data       records on this page
 * @param <T>        record type
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PageResponse<T>(
        int page,
        @JsonProperty("per_page") int perPage,
        int total,
        @JsonProperty("total_pages") int totalPages,
        List<T> data) {

    /** Returns {@link #data()} or an empty list when the upstream sent {@code null}. */
    public List<T> dataOrEmpty() {
        return data == null ? List.of() : data;
    }
}
