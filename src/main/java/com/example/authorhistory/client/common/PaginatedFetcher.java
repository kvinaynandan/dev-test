package com.example.authorhistory.client.common;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.IntFunction;

/**
 * Reusable pagination strategy for page-numbered jsonmock endpoints.
 *
 * <p>Loads page 1, reads {@code total_pages} from it, then loads pages 2..N sequentially and
 * concatenates their {@code data} in page order. Any exception thrown by the page loader
 * propagates immediately, so callers never receive partial results.
 */
public final class PaginatedFetcher {

    private PaginatedFetcher() {
    }

    /**
     * Fetches and concatenates every page.
     *
     * @param pageLoader loads a single page given its 1-based page number
     * @param <T>        record type
     * @return all records across all pages, in page order (unmodifiable)
     */
    public static <T> List<T> fetchAll(IntFunction<PageResponse<T>> pageLoader) {
        Objects.requireNonNull(pageLoader, "pageLoader");
        PageResponse<T> first = pageLoader.apply(1);
        List<T> all = new ArrayList<>(first.dataOrEmpty());
        for (int page = 2; page <= first.totalPages(); page++) {
            all.addAll(pageLoader.apply(page).dataOrEmpty());
        }
        return Collections.unmodifiableList(all);
    }
}
