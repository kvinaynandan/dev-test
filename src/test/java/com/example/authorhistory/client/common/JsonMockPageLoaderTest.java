package com.example.authorhistory.client.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.io.IOException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class JsonMockPageLoaderTest {

    private static final String BASE = "http://jsonmock.test";

    private record Item(String name) {
    }

    private MockRestServiceServer server;
    private JsonMockPageLoader<Item> loader;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE);
        server = MockRestServiceServer.bindTo(builder).build();
        loader = new JsonMockPageLoader<>(builder.build(), "/api/items", "name",
                new ParameterizedTypeReference<PageResponse<Item>>() { });
    }

    @Test
    void buildsUrlWithFilterAndPageAndMapsEnvelope() {
        server.expect(requestTo(BASE + "/api/items?name=bob&page=2"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {"page":2,"per_page":10,"total":11,"total_pages":2,"data":[{"name":"x","extra":1}],"other":true}
                        """, MediaType.APPLICATION_JSON));

        PageResponse<Item> page = loader.load("bob", 2);

        assertThat(page.page()).isEqualTo(2);
        assertThat(page.perPage()).isEqualTo(10);
        assertThat(page.total()).isEqualTo(11);
        assertThat(page.totalPages()).isEqualTo(2);
        assertThat(page.data()).containsExactly(new Item("x"));
        server.verify();
    }

    @Test
    void percentEncodesFilterValue() {
        server.expect(requestTo(BASE + "/api/items?name=a%20b%26c%3Dd&page=1"))
                .andRespond(withSuccess("{\"page\":1,\"per_page\":10,\"total\":0,\"total_pages\":0,\"data\":[]}",
                        MediaType.APPLICATION_JSON));

        assertThat(loader.load("a b&c=d", 1).data()).isEmpty();
        server.verify();
    }

    @Test
    void wrapsHttpErrorInUpstreamException() {
        server.expect(requestTo(BASE + "/api/items?name=bob&page=1")).andRespond(withServerError());

        assertThatThrownBy(() -> loader.load("bob", 1))
                .isInstanceOf(UpstreamClientException.class)
                .hasMessageContaining("/api/items")
                .hasMessageContaining("page 1");
    }

    @Test
    void wrapsIoErrorInUpstreamException() {
        server.expect(requestTo(BASE + "/api/items?name=bob&page=1"))
                .andRespond(request -> {
                    throw new IOException("connection reset");
                });

        assertThatThrownBy(() -> loader.load("bob", 1)).isInstanceOf(UpstreamClientException.class);
    }

    @Test
    void wrapsUnreadableBodyInUpstreamException() {
        server.expect(requestTo(BASE + "/api/items?name=bob&page=1"))
                .andRespond(withSuccess("not json", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> loader.load("bob", 1)).isInstanceOf(UpstreamClientException.class);
    }

    @Test
    void rejectsEmptyBody() {
        server.expect(requestTo(BASE + "/api/items?name=bob&page=1")).andRespond(withNoContent());

        assertThatThrownBy(() -> loader.load("bob", 1))
                .isInstanceOf(UpstreamClientException.class)
                .hasMessageContaining("Empty response");
    }
}
