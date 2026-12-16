package com.example.authorhistory.client.articles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.example.authorhistory.Fixtures;
import com.example.authorhistory.client.common.UpstreamClientException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class RestArticleClientTest {

    private static final String BASE = "http://jsonmock.test";

    private MockRestServiceServer server;
    private RestArticleClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE);
        server = MockRestServiceServer.bindTo(builder).build();
        client = new RestArticleClient(builder.build());
    }

    @Test
    void fetchesAllPagesFromRealResponses() {
        server.expect(requestTo(BASE + "/api/articles?author=coloneltcb&page=1"))
                .andRespond(withSuccess(Fixtures.read("articles-coloneltcb-page-1.json"), MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE + "/api/articles?author=coloneltcb&page=2"))
                .andRespond(withSuccess(Fixtures.read("articles-coloneltcb-page-2.json"), MediaType.APPLICATION_JSON));

        List<Article> articles = client.findAllByAuthor("coloneltcb");

        assertThat(articles).hasSize(14);
        assertThat(articles.getFirst()).isEqualTo(new Article("Paul Allen has died", null, "coloneltcb"));
        assertThat(articles.get(10).title()).isNull();
        assertThat(articles.get(10).storyTitle()).startsWith("How Uber Used Secret");
        server.verify();
    }

    @Test
    void failsWhenAnyPageFails() {
        server.expect(requestTo(BASE + "/api/articles?author=coloneltcb&page=1"))
                .andRespond(withSuccess(Fixtures.read("articles-coloneltcb-page-1.json"), MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE + "/api/articles?author=coloneltcb&page=2"))
                .andRespond(withServerError());

        assertThatThrownBy(() -> client.findAllByAuthor("coloneltcb")).isInstanceOf(UpstreamClientException.class);
    }
}
