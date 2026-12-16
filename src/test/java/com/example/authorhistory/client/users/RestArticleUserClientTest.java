package com.example.authorhistory.client.users;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.example.authorhistory.Fixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class RestArticleUserClientTest {

    private static final String BASE = "http://jsonmock.test";

    private MockRestServiceServer server;
    private RestArticleUserClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE);
        server = MockRestServiceServer.bindTo(builder).build();
        client = new RestArticleUserClient(builder.build());
    }

    @Test
    void mapsUserFromRealResponse() {
        server.expect(requestTo(BASE + "/api/article_users?username=WisNorCan&page=1"))
                .andRespond(withSuccess(Fixtures.read("users-WisNorCan.json"), MediaType.APPLICATION_JSON));

        assertThat(client.findByUsername("WisNorCan"))
                .contains(new ArticleUser("WisNorCan", "bayesian optimist"));
        server.verify();
    }

    @Test
    void returnsEmptyWhenUserDoesNotExist() {
        server.expect(requestTo(BASE + "/api/article_users?username=ghost&page=1"))
                .andRespond(withSuccess(Fixtures.read("users-empty.json"), MediaType.APPLICATION_JSON));

        assertThat(client.findByUsername("ghost")).isEmpty();
        server.verify();
    }
}
