package com.example.authorhistory.client.articles;

import java.util.List;

/** Port to the {@code articles} data source. */
public interface ArticleClient {

    /**
     * Returns every article of an author across all upstream pages, in upstream order.
     *
     * @param author author username (the upstream matches case-insensitively)
     * @return all articles, possibly empty
     * @throws com.example.authorhistory.client.common.UpstreamClientException on upstream failure
     */
    List<Article> findAllByAuthor(String author);
}
