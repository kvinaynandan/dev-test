package com.example.authorhistory.client.users;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * A record from {@code /api/article_users}. Only the fields this service needs are mapped;
 * the rest (id, submitted, comment_count, ...) are ignored.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ArticleUser(String username, String about) {
}
