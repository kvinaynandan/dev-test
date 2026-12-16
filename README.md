# Author History API

A Spring Boot 4 service that exposes **`getAuthorHistory`** as an HTTP GET endpoint. Given an
author's username, it returns that author's `about` text followed by the title of every article
they wrote, collected from two upstream jsonmock APIs across all result pages.

```
GET /api/v1/authors/coloneltcb/history
→ 200 ["I work at Twilio, …", "Paul Allen has died", "No Thank You, Mr. Pecker", …]   (15 entries)
```

| Document | Contents |
|---|---|
| [docs/PROBLEM-STATEMENT.md](docs/PROBLEM-STATEMENT.md) | The original problem statement |
| [docs/HOW-TO-RUN.md](docs/HOW-TO-RUN.md) | Step-by-step: Docker Compose, Maven, jar, configuration, troubleshooting |
| [docs/DATA-MODEL.md](docs/DATA-MODEL.md) | Upstream APIs, their fields, and what we found by calling them |
| [docs/DECISIONS.md](docs/DECISIONS.md) | Design decisions, with context and alternatives |
| Swagger UI (while running) | http://localhost:8080/swagger-ui.html, with the OpenAPI JSON at `/v3/api-docs` |

---

## 1. The problem

For an author `<authorName>`:

1. Start an empty `history` list.
2. Query `https://jsonmock.hackerrank.com/api/article_users?username=<authorName>`.
3. Add the user's `about` value, unless it is `null` or empty.
4. Query `https://jsonmock.hackerrank.com/api/articles?author=<authorName>`.
5. For each record, add its `title`.
6. If `title` is `null` or empty, add `story_title` instead.
7. If both are `null` or empty, skip the record.
8. Use `total_pages` to fetch every page (`&page=n`), repeating steps 4 and 5.
9. Return `history`.

## 2. API contract

`GET /api/v1/authors/{author}/history` (JSON)

| Situation | Status | Body |
|---|---|---|
| Author exists | `200` | JSON array of strings: `about` first (if present), then titles in upstream page order |
| Author exists but has no `about` and no usable titles | `200` | `[]` |
| Author not found in `article_users` | `404` | RFC 9457 `application/problem+json` |
| Author is blank (for example `%20`) | `400` | `application/problem+json` |
| Upstream error, timeout, or unreadable response on **any** page | `502` | `application/problem+json`. No partial data is returned |

Example error:

```json
{
  "type": "about:blank",
  "title": "Author not found",
  "status": 404,
  "detail": "Author 'ghost' was not found",
  "instance": "/api/v1/authors/ghost/history",
  "author": "ghost"
}
```

Values are returned **exactly as the upstream sends them**. For example, `about` can contain `<p>`
markup. Upstream matching is case-insensitive, so `ColonelTCB` and `coloneltcb` return the same result.

## 3. Running it

Full instructions: **[docs/HOW-TO-RUN.md](docs/HOW-TO-RUN.md)**.

**With Docker** (no local JDK needed):

```bash
docker compose up --build -d
curl -s localhost:8080/api/v1/authors/coloneltcb/history
docker compose down
```

**With Maven** (requires Java 25 and Maven 3.9+; no database):

```bash
mvn spring-boot:run                       # start on :8080
curl -s localhost:8080/api/v1/authors/coloneltcb/history
curl -s localhost:8080/api/v1/authors/WisNorCan/history    # ["bayesian optimist","Switch from Chrome to Firefox"]
curl -si localhost:8080/api/v1/authors/ghost/history       # 404 problem+json
```

Or build and run the jar:

```bash
mvn clean verify
java -jar target/author-history-0.0.1-SNAPSHOT.jar
```

Other endpoints: `/actuator/health`, `/swagger-ui.html`, `/v3/api-docs`.

### Configuration (`src/main/resources/application.yml`)

| Property | Default | Purpose |
|---|---|---|
| `author-history.jsonmock.base-url` | `https://jsonmock.hackerrank.com` | Upstream root URL |
| `author-history.jsonmock.connect-timeout` | `2s` | TCP connect timeout |
| `author-history.jsonmock.read-timeout` | `5s` | Response timeout, applied to each upstream call |

Any property can be overridden with an environment variable, for example
`AUTHOR_HISTORY_JSONMOCK_READ_TIMEOUT=10s`.

## 4. Architecture

```
HTTP ─▶ api/AuthorHistoryController ─▶ service/AuthorHistoryService ─┬─▶ client/users/ArticleUserClient ──┐
        api/GlobalExceptionHandler        service/HistoryEntryResolver └─▶ client/articles/ArticleClient ──┤
                                                                                                          ▼
                                                    client/common: PaginatedFetcher + JsonMockPageLoader ─▶ RestClient ─▶ jsonmock
```

```
com.example.authorhistory
├── api/                 Web layer: endpoint, input validation, error → ProblemDetail mapping
├── service/             Business rules (steps 1–9); no HTTP or JSON details
│   ├── AuthorHistoryService      orchestration
│   ├── HistoryEntryResolver      about / title → story_title → skip rules
│   └── AuthorNotFoundException
├── client/
│   ├── common/          Code shared by every upstream client
│   │   ├── PageResponse<T>           envelope: page, per_page, total, total_pages, data
│   │   ├── PaginatedFetcher          page 1 → total_pages → pages 2..N
│   │   ├── JsonMockPageLoader<T>     URL building/encoding + error translation for one page
│   │   └── UpstreamClientException
│   ├── users/           ArticleUserClient (interface) + RestArticleUserClient, ArticleUser
│   └── articles/        ArticleClient (interface) + RestArticleClient, Article
└── config/              JsonMockProperties (typed config), RestClientConfig (timeouts)
```

**How to extend it.** The service depends only on the `ArticleUserClient` and `ArticleClient`
interfaces. To add a data source, add a package under `client/` with an interface and a
`Rest…Client` that reuses `JsonMockPageLoader` and `PaginatedFetcher`, typically 15–20 lines.
Caching, retries or parallel page fetching can be added behind the same interfaces without
changing the service or the controller. See [DECISIONS.md](docs/DECISIONS.md) (ADR-003, ADR-004).

## 5. Testing

```bash
mvn verify          # all offline tests + JaCoCo coverage gate (≥ 90% line and branch)
mvn test -Plive     # smoke tests against the real jsonmock API (needs internet)
```

The coverage report is written to `target/site/jacoco/index.html`. Current coverage is **100% of
lines and branches** across 49 offline tests.

| Test class | Type | What it checks |
|---|---|---|
| `HistoryEntryResolverTest` | Unit, parameterised | Every null/empty combination of `about`, `title` and `story_title`; values unchanged |
| `AuthorHistoryServiceTest` | Unit, Mockito | Order, empty about, `[]` vs 404, articles not queried for an unknown author, failure propagation |
| `PaginatedFetcherTest` | Unit | 0, 1 and N pages, stops at `total_pages`, null `data`, failure on any page aborts |
| `JsonMockPageLoaderTest` | Client, `MockRestServiceServer` | URL and `page` param, percent-encoding (`a b&c=d`), unknown fields ignored, 5xx/IO/bad JSON/empty body → `UpstreamClientException` |
| `RestArticleUserClientTest`, `RestArticleClientTest` | Client, real fixtures | Mapping real responses, 2-page walk, failure on page 2 |
| `AuthorHistoryControllerTest` | `@WebMvcTest` | 200, `[]`, 400, 404 and 502 with the ProblemDetail shape |
| `AuthorHistoryIntegrationTest` | `@SpringBootTest` + in-process stub server | Full stack with captured responses: 15-entry `coloneltcb`, `WisNorCan` fallback and skip, `saintamh` empty about, 404, mid-pagination 500 → 502, timeout → 502, OpenAPI and health |
| `LiveJsonMockSmokeTest` | `@Tag("live")`, off by default | Real API: `coloneltcb` returns 15 entries; an unknown author returns 404 |

Fixtures in `src/test/resources/fixtures/` were **captured from the real API** on 2026-12-15, so
offline tests use realistic data, including the actual null and empty-title records.

## 6. Out of scope

Caching, retries, parallel page fetching, rate limiting, and authentication.
[DECISIONS.md](docs/DECISIONS.md) explains why each was left out and how to add it.

## License

[Apache License 2.0](LICENSE)
