package com.example.authorhistory.client.articles;

import com.example.authorhistory.client.common.JsonMockPageLoader;
import com.example.authorhistory.client.common.PageResponse;
import com.example.authorhistory.client.common.PaginatedFetcher;
import java.util.List;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** {@link ArticleClient} backed by {@code GET /api/articles?author=...&page=n}. */
@Component
public class RestArticleClient implements ArticleClient {

    static final String PATH = "/api/articles";

    private final JsonMockPageLoader<Article> pageLoader;

    public RestArticleClient(RestClient jsonMockRestClient) {
        this.pageLoader = new JsonMockPageLoader<>(jsonMockRestClient, PATH, "author",
                new ParameterizedTypeReference<PageResponse<Article>>() { });
    }

    @Override
    public List<Article> findAllByAuthor(String author) {
        return PaginatedFetcher.fetchAll(page -> pageLoader.load(author, page));
    }
}
