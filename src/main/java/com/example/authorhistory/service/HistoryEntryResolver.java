package com.example.authorhistory.service;

import com.example.authorhistory.client.articles.Article;
import com.example.authorhistory.client.users.ArticleUser;
import java.util.Optional;

/**
 * Field-selection rules from the problem statement, kept in one place.
 *
 * <p>"Empty" means {@code null} or the empty string {@code ""}, exactly as the statement says.
 * Values are returned unchanged (no trimming, no HTML stripping).
 */
public final class HistoryEntryResolver {

    private HistoryEntryResolver() {
    }

    /** Step 3: the user's {@code about} value, unless it is null or empty. */
    public static Optional<String> about(ArticleUser user) {
        return valueOf(user.about());
    }

    /**
     * Steps 5-7: the article's {@code title}; if that is null or empty, its {@code story_title};
     * if both are null or empty, nothing (the record is ignored).
     */
    public static Optional<String> title(Article article) {
        return valueOf(article.title()).or(() -> valueOf(article.storyTitle()));
    }

    private static Optional<String> valueOf(String value) {
        return value == null || value.isEmpty() ? Optional.empty() : Optional.of(value);
    }
}
