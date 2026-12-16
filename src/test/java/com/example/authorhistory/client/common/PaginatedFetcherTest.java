package com.example.authorhistory.client.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PaginatedFetcherTest {

    private static PageResponse<String> page(int page, int totalPages, List<String> data) {
        return new PageResponse<>(page, 10, 0, totalPages, data);
    }

    @Test
    void returnsEmptyListWhenNoResults() {
        List<Integer> requested = new ArrayList<>();
        List<String> result = PaginatedFetcher.fetchAll(p -> {
            requested.add(p);
            return page(p, 0, List.of());
        });

        assertThat(result).isEmpty();
        assertThat(requested).containsExactly(1);
    }

    @Test
    void fetchesSinglePageOnlyOnce() {
        List<Integer> requested = new ArrayList<>();
        List<String> result = PaginatedFetcher.fetchAll(p -> {
            requested.add(p);
            return page(p, 1, List.of("a", "b"));
        });

        assertThat(result).containsExactly("a", "b");
        assertThat(requested).containsExactly(1);
    }

    @Test
    void fetchesEveryPageInOrderBasedOnTotalPagesOfFirstPage() {
        Map<Integer, List<String>> pages = Map.of(1, List.of("a", "b"), 2, List.of("c"), 3, List.of("d", "e"));
        List<Integer> requested = new ArrayList<>();

        List<String> result = PaginatedFetcher.fetchAll(p -> {
            requested.add(p);
            return page(p, 3, pages.get(p));
        });

        assertThat(result).containsExactly("a", "b", "c", "d", "e");
        assertThat(requested).containsExactly(1, 2, 3);
    }

    @Test
    void treatsNullDataAsEmpty() {
        List<String> result = PaginatedFetcher.fetchAll(p -> page(p, 2, p == 1 ? null : List.of("x")));

        assertThat(result).containsExactly("x");
    }

    @Test
    void failsWholeFetchWhenAnyPageFails() {
        assertThatThrownBy(() -> PaginatedFetcher.fetchAll(p -> {
            if (p == 2) {
                throw new UpstreamClientException("page 2 down");
            }
            return page(p, 3, List.of("a"));
        })).isInstanceOf(UpstreamClientException.class).hasMessage("page 2 down");
    }

    @Test
    void returnsUnmodifiableList() {
        List<String> result = PaginatedFetcher.fetchAll(p -> page(p, 1, List.of("a")));

        assertThatThrownBy(() -> result.add("b")).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void rejectsNullLoader() {
        assertThatThrownBy(() -> PaginatedFetcher.fetchAll(null)).isInstanceOf(NullPointerException.class);
    }
}
