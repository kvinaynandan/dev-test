package com.example.authorhistory;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.json.JsonMapper;

/**
 * Full-stack test: the real Spring context and HTTP stack, with the upstream replaced by an
 * in-process HTTP server that replays responses captured from jsonmock.hackerrank.com.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AuthorHistoryIntegrationTest {

    private static final String EMPTY_PAGE = "{\"page\":1,\"per_page\":10,\"total\":0,\"total_pages\":0,\"data\":[]}";

    /** Upstream path + query -> response; a missing key yields an empty page. */
    private static final Map<String, Stub> STUBS = new ConcurrentHashMap<>();
    private static final List<String> REQUESTS = new CopyOnWriteArrayList<>();
    private static final HttpServer UPSTREAM = startUpstream();

    private final HttpClient http = HttpClient.newHttpClient();
    private final JsonMapper json = JsonMapper.builder().build();

    @LocalServerPort
    private int port;

    private record Stub(int status, String body, long delayMillis) {
    }

    @DynamicPropertySource
    static void upstream(DynamicPropertyRegistry registry) {
        registry.add("author-history.jsonmock.base-url",
                () -> "http://localhost:" + UPSTREAM.getAddress().getPort());
        registry.add("author-history.jsonmock.read-timeout", () -> "500ms");
    }

    @AfterAll
    static void stopUpstream() {
        UPSTREAM.stop(0);
    }

    @BeforeEach
    void resetUpstream() {
        STUBS.clear();
        REQUESTS.clear();
    }

    @Test
    void aggregatesAboutAndTitlesAcrossAllPages() throws Exception {
        stub("/api/article_users?username=coloneltcb&page=1", "users-coloneltcb.json");
        stub("/api/articles?author=coloneltcb&page=1", "articles-coloneltcb-page-1.json");
        stub("/api/articles?author=coloneltcb&page=2", "articles-coloneltcb-page-2.json");

        HttpResponse<String> response = call("coloneltcb");

        assertThat(response.statusCode()).isEqualTo(200);
        List<String> history = List.of(json.readValue(response.body(), String[].class));
        assertThat(history).hasSize(15);
        assertThat(history.getFirst()).startsWith("I work at Twilio");
        assertThat(history.get(1)).isEqualTo("Paul Allen has died");
        assertThat(history.get(11)).startsWith("How Uber Used Secret"); // story_title fallback
        assertThat(history.getLast()).startsWith("Hijack of Amazon");
        assertThat(REQUESTS).containsExactly(
                "/api/article_users?username=coloneltcb&page=1",
                "/api/articles?author=coloneltcb&page=1",
                "/api/articles?author=coloneltcb&page=2");
    }

    @Test
    void usesStoryTitleAndSkipsRecordsWithoutAnyTitle() throws Exception {
        stub("/api/article_users?username=WisNorCan&page=1", "users-WisNorCan.json");
        stub("/api/articles?author=WisNorCan&page=1", "articles-WisNorCan-page-1.json");

        HttpResponse<String> response = call("WisNorCan");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(json.readValue(response.body(), String[].class))
                .containsExactly("bayesian optimist", "Switch from Chrome to Firefox");
    }

    @Test
    void omitsEmptyAbout() throws Exception {
        stub("/api/article_users?username=saintamh&page=1", "users-saintamh.json");
        stub("/api/articles?author=saintamh&page=1", "articles-saintamh-page-1.json");

        HttpResponse<String> response = call("saintamh");

        assertThat(json.readValue(response.body(), String[].class))
                .containsExactly("Google Is Eating Our Mail", "Why I’m Suing the US Government");
    }

    @Test
    void returnsEmptyArrayForKnownAuthorWithoutEntries() throws Exception {
        STUBS.put("/api/article_users?username=quiet&page=1", new Stub(200, """
                {"page":1,"per_page":10,"total":1,"total_pages":1,"data":[{"username":"quiet","about":null}]}
                """, 0));

        HttpResponse<String> response = call("quiet");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).isEqualTo("[]");
    }

    @Test
    void returns404ForUnknownAuthorWithoutQueryingArticles() throws Exception {
        HttpResponse<String> response = call("ghost");

        assertThat(response.statusCode()).isEqualTo(404);
        assertThat(response.headers().firstValue("Content-Type")).hasValueSatisfying(
                ct -> assertThat(ct).startsWith("application/problem+json"));
        assertThat(REQUESTS).containsExactly("/api/article_users?username=ghost&page=1");
    }

    @Test
    void returns502WhenUpstreamFailsMidPagination() throws Exception {
        stub("/api/article_users?username=coloneltcb&page=1", "users-coloneltcb.json");
        stub("/api/articles?author=coloneltcb&page=1", "articles-coloneltcb-page-1.json");
        STUBS.put("/api/articles?author=coloneltcb&page=2", new Stub(500, "{}", 0));

        assertThat(call("coloneltcb").statusCode()).isEqualTo(502);
    }

    @Test
    void returns502WhenUpstreamTimesOut() throws Exception {
        STUBS.put("/api/article_users?username=slow&page=1", new Stub(200, EMPTY_PAGE, 2_000));

        assertThat(call("slow").statusCode()).isEqualTo(502);
    }

    @Test
    void exposesOpenApiDocumentAndHealth() throws Exception {
        HttpResponse<String> apiDocs = get("/v3/api-docs");
        assertThat(apiDocs.statusCode()).isEqualTo(200);
        assertThat(apiDocs.body()).contains("/api/v1/authors/{author}/history");

        assertThat(get("/actuator/health").statusCode()).isEqualTo(200);
    }

    private HttpResponse<String> call(String author) throws Exception {
        return get("/api/v1/authors/" + author + "/history");
    }

    private HttpResponse<String> get(String path) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private static void stub(String pathAndQuery, String fixture) {
        STUBS.put(pathAndQuery, new Stub(200, Fixtures.read(fixture), 0));
    }

    private static HttpServer startUpstream() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            server.createContext("/", AuthorHistoryIntegrationTest::handle);
            // one thread per request, so a deliberately slow stub never blocks the next test
            server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
            server.start();
            return server;
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static void handle(HttpExchange exchange) throws IOException {
        String key = exchange.getRequestURI().getRawPath() + "?" + exchange.getRequestURI().getRawQuery();
        REQUESTS.add(key);
        Stub stub = STUBS.getOrDefault(key, new Stub(200, EMPTY_PAGE, 0));
        if (stub.delayMillis() > 0) {
            try {
                Thread.sleep(stub.delayMillis());
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
        }
        byte[] body = stub.body().getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        try {
            exchange.sendResponseHeaders(stub.status(), body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        } catch (IOException ignored) {
            // client gave up (timeout test)
        } finally {
            exchange.close();
        }
    }
}
