package com.example.authorhistory.client.users;

import java.util.Optional;

/** Port to the {@code article_users} data source. */
public interface ArticleUserClient {

    /**
     * Looks up an author by username.
     *
     * @param username exact username (the upstream matches case-insensitively)
     * @return the user, or empty if the upstream has no such user
     * @throws com.example.authorhistory.client.common.UpstreamClientException on upstream failure
     */
    Optional<ArticleUser> findByUsername(String username);
}
