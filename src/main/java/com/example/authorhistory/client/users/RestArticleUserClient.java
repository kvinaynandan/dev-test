package com.example.authorhistory.client.users;

import com.example.authorhistory.client.common.JsonMockPageLoader;
import com.example.authorhistory.client.common.PageResponse;
import com.example.authorhistory.client.common.PaginatedFetcher;
import java.util.Optional;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** {@link ArticleUserClient} backed by {@code GET /api/article_users?username=...}. */
@Component
public class RestArticleUserClient implements ArticleUserClient {

    static final String PATH = "/api/article_users";

    private final JsonMockPageLoader<ArticleUser> pageLoader;

    public RestArticleUserClient(RestClient jsonMockRestClient) {
        this.pageLoader = new JsonMockPageLoader<>(jsonMockRestClient, PATH, "username",
                new ParameterizedTypeReference<PageResponse<ArticleUser>>() { });
    }

    @Override
    public Optional<ArticleUser> findByUsername(String username) {
        return PaginatedFetcher.fetchAll(page -> pageLoader.load(username, page))
                .stream()
                .findFirst();
    }
}
