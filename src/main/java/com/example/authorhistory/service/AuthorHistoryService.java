package com.example.authorhistory.service;

import com.example.authorhistory.client.articles.ArticleClient;
import com.example.authorhistory.client.users.ArticleUser;
import com.example.authorhistory.client.users.ArticleUserClient;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

/** Implements {@code getAuthorHistory} as described in the problem statement. */
@Service
public class AuthorHistoryService {

    private final ArticleUserClient articleUserClient;
    private final ArticleClient articleClient;

    public AuthorHistoryService(ArticleUserClient articleUserClient, ArticleClient articleClient) {
        this.articleUserClient = articleUserClient;
        this.articleClient = articleClient;
    }

    /**
     * Builds the author's history: the {@code about} text (if present) followed by the title of
     * every article across all pages, in upstream order.
     *
     * @param author author username
     * @return history entries; empty if the author exists but has no usable about/titles
     * @throws AuthorNotFoundException if the author is not in {@code article_users}
     * @throws com.example.authorhistory.client.common.UpstreamClientException on upstream failure
     */
    public List<String> getAuthorHistory(String author) {
        // Step 1
        List<String> history = new ArrayList<>();

        // Steps 2-3
        ArticleUser user = articleUserClient.findByUsername(author)
                .orElseThrow(() -> new AuthorNotFoundException(author));
        HistoryEntryResolver.about(user).ifPresent(history::add);

        // Steps 4-8 (the client walks every page)
        articleClient.findAllByAuthor(author).stream()
                .map(HistoryEntryResolver::title)
                .flatMap(Optional::stream)
                .forEach(history::add);

        // Step 9
        return List.copyOf(history);
    }
}
