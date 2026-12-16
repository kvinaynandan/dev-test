# Decision log

Lightweight Architecture Decision Records (ADRs). Each one records the context, the decision, and
the alternatives considered. Status is **Accepted** unless noted.

| ADR | Decision |
|---|---|
| 001 | Spring Boot 4.2 on Java 25, Maven, no database |
| 002 | Code-first API with generated OpenAPI docs (not API-first) |
| 003 | Feature packages with one client interface per upstream source |
| 004 | One generic, sequential pagination component |
| 005 | Response body is a plain JSON array of strings |
| 006 | "Empty" means `null` or `""`; values returned unchanged |
| 007 | Unknown author → 404; known author with no entries → `200 []` |
| 008 | Any upstream failure fails the whole request (502), with no partial data |
| 009 | Blank author rejected with 400 |
| 010 | RFC 9457 ProblemDetail for all errors |
| 011 | Spring `RestClient` with explicit timeouts |
| 012 | Test strategy and coverage gate |
| 013 | Features left out on purpose |
| 014 | Container image: multi-stage, layered, non-root |

---

## ADR-001: Spring Boot 4.2 on Java 25, Maven, no database

- **Context:** The brief asks for Spring Boot 4.x. The data is small, read-only, and owned by the upstream API.
- **Decision:** Spring Boot 4.2.0 (current release), Spring MVC, Java 25 (installed LTS), Maven. No database or JPA.
- **Consequences:** Every request reads live upstream data. No persistence to maintain.

## ADR-002: Code-first API with generated OpenAPI docs

- **Context:** The preferred style is API-first, but the brief says not to use it here.
- **Decision:** Write the controller first and generate the OpenAPI 3 document and Swagger UI with springdoc 3.x. `@Operation` and `@ApiResponse` annotations describe every status code.
- **Alternatives:** API-first with openapi-generator (deferred). Moving to it later means exporting `/v3/api-docs` as the starting spec.

## ADR-003: Feature packages with one client interface per upstream source

- **Context:** The service talks to several upstream sources ("multiple clients"). We were asked to keep it simple while showing it can be extended later.
- **Decision:** Packages `api`, `service`, `client/{common,users,articles}`, `config`. Each upstream source has an interface (`ArticleUserClient`, `ArticleClient`) and one `RestClient` implementation. The service depends only on the interfaces.
- **Consequences:** A new source is a new package that reuses `client/common`. Caching, retries or a different transport can be added as another implementation or a decorator, without touching the service or the controller.
- **Alternatives:** A multi-module Maven build was rejected as too heavy for about ten classes. Spring HTTP interface clients (`@HttpExchange`) were rejected because the shared page loader already keeps each client to a few lines and gives one place for error translation.

## ADR-004: One generic, sequential pagination component

- **Context:** Step 8 requires fetching every page based on `total_pages`. Both endpoints use the same envelope.
- **Decision:** `PaginatedFetcher.fetchAll(pageLoader)` loads page 1, reads `total_pages`, then loads pages 2..N **one after another** and concatenates them in page order. `JsonMockPageLoader` builds `?<filter>=<value>&page=<n>` using encoded URI variables.
- **Why sequential:** The brief asks for iterative fetching behind a single GET call. It also keeps the output order deterministic and the code simple.
- **Alternatives:** Parallel fetching of pages 2..N (deferred; easy to add inside `PaginatedFetcher`). Looping until `data` is empty was rejected because it costs one extra call and ignores `total_pages`.

## ADR-005: Response body is a plain JSON array of strings

- **Context:** The function returns a list of strings, and the brief asks for a simple response model.
- **Decision:** `200` returns a JSON `string[]` with no wrapper object.
- **Trade-off:** There is no room to add metadata such as counts later without a new API version. The endpoint is under `/api/v1` for that reason.

## ADR-006: "Empty" means `null` or `""`; values returned unchanged

- **Context:** The statement says "if the about field is empty or null" and "if the title field is null or empty".
- **Decision:** Follow the statement literally: a value counts as missing only if it is `null` or `""`. No trimming or HTML stripping. This logic lives in one place, `HistoryEntryResolver`.
- **Consequences:** A whitespace-only value would be returned as-is. The current data has none.

## ADR-007: Unknown author → 404; known author with no entries → `200 []`

- **Context:** Decided during plan review.
- **Decision:** If `article_users` has no record for the username, return `404` and **skip** the articles query. If the user exists but contributes no `about` and no usable titles, return `200 []`.
- **Evidence:** Every author in `articles` has a matching `article_users` record, so the users lookup alone is enough to decide existence (DATA-MODEL finding 10).

## ADR-008: Any upstream failure fails the whole request (502)

- **Context:** Decided during plan review: partial data is not acceptable.
- **Decision:** Any HTTP error, I/O error, timeout, unreadable or empty body on any page raises `UpstreamClientException`, which becomes `502 Bad Gateway`. Details are logged on the server, not returned to the caller.

## ADR-009: Blank author rejected with 400

- **Context:** The upstream ignores an empty `author` filter and returns **every** article (DATA-MODEL finding 9).
- **Decision:** `@NotBlank` on the path variable, using Spring's built-in method validation, returns `400` before any upstream call.

## ADR-010: RFC 9457 ProblemDetail for all errors

- **Decision:** `GlobalExceptionHandler` extends `ResponseEntityExceptionHandler` and returns `application/problem+json`. Responses include `title`, `status`, `detail` and `instance`, and the 404 also includes `author`.

## ADR-011: Spring `RestClient` with explicit timeouts

- **Decision:** One `RestClient` bean using the JDK `HttpClient`, with connect timeout `2s` and read timeout `5s` by default, set through `@ConfigurationProperties` (`author-history.jsonmock.*`). The base URL is configurable so tests can point at a local stub.
- **Alternatives:** `WebClient` was rejected because a blocking MVC app does not need reactive code. `RestTemplate` was rejected because it is in maintenance mode.

## ADR-012: Test strategy and coverage gate

- **Decision:** Test each layer on its own and add one full-stack test.
  - Rules (`HistoryEntryResolver`) and pagination (`PaginatedFetcher`): plain unit tests.
  - Clients: `MockRestServiceServer` with fixtures captured from the real API.
  - Web layer: `@WebMvcTest`.
  - Full stack: `@SpringBootTest` against an in-process JDK `HttpServer` that replays the fixtures. This avoids a WireMock dependency, which has no stable release for Boot 4 / Jetty 12 yet.
  - Live smoke tests are tagged `live` and run only with `-Plive`, so CI never depends on a third-party site.
- **Gate:** JaCoCo `check` fails `mvn verify` below 90% line or branch coverage. Current coverage is 100%. Only the `main()` bootstrap class is excluded.

## ADR-013: Features left out on purpose

| Feature | Why not now | How to add it later |
|---|---|---|
| Caching | Data is tiny and live reads are simple | Spring Cache `@Cacheable` on the client implementations |
| Retries / circuit breaker | Keeps behaviour predictable for the exercise | Spring `@Retryable` or Resilience4j around `JsonMockPageLoader` |
| Parallel page fetch | ADR-004 | Virtual-thread executor inside `PaginatedFetcher` |
| Auth, rate limiting | Not requested | Spring Security; a gateway or Bucket4j |

## ADR-014: Container image: multi-stage, layered, non-root

- **Context:** The service should run anywhere without a local JDK (added after the initial delivery).
- **Decision:** A hand-written multi-stage `Dockerfile`. The build stage uses `maven:3.9-eclipse-temurin-25` and runs `mvn verify` by default, so the image is only built if tests and the coverage gate pass. The runtime stage uses `eclipse-temurin:25-jre`. The Boot jar is extracted with `-Djarmode=tools … extract --layers` so Docker can cache the dependency layer. The container runs as a non-root user, sizes its heap from the container limit, and has a `HEALTHCHECK` on `/actuator/health`. `compose.yaml` adds port mapping, environment overrides and a memory limit.
- **Alternatives:** Cloud Native Buildpacks (`mvn spring-boot:build-image`) need no Dockerfile but are slower and harder to see into. Distroless or jlink images are smaller but have no shell or curl for the health check.
