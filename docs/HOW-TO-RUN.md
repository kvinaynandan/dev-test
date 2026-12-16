# How to run

There are three ways to run the service. Each one serves the API on **http://localhost:8080**.

| Option | Needs | Best for |
|---|---|---|
| [A. Docker Compose](#a-docker-compose-recommended) | Docker Desktop (Compose v2) | Running it without a local JDK |
| [B. Maven](#b-maven-local-development) | Java 25, Maven 3.9+ | Development with fast restarts |
| [C. Executable jar](#c-executable-jar) | Java 25, Maven 3.9+ | Running the built artifact |

All options need internet access, because the service calls `https://jsonmock.hackerrank.com`.

---

## A. Docker Compose (recommended)

```bash
docker compose up --build -d      # build the image (runs the test suite) and start the container
docker compose ps                 # wait for STATUS "healthy" (~20 s)
docker compose logs -f            # follow logs (Ctrl+C to stop following)
docker compose down               # stop and remove the container
```

The image build runs the offline test suite and the coverage gate, so a failing test fails the
build. To build faster without tests:

```bash
docker compose build --build-arg SKIP_TESTS=true && docker compose up -d
```

### Plain Docker (without Compose)

```bash
docker build -t author-history:0.0.1-SNAPSHOT .
docker run -d --name author-history -p 8080:8080 author-history:0.0.1-SNAPSHOT
docker stop author-history && docker rm author-history
```

### About the image

| Aspect | Detail |
|---|---|
| Build | Multi-stage: `maven:3.9-eclipse-temurin-25` → `eclipse-temurin:25-jre` |
| Layers | The Spring Boot jar is split into dependency and application layers, so a code change rebuilds only a small layer |
| User | Runs as the non-root user `app` |
| Memory | Heap is 75% of the container limit (`mem_limit: 512m` in `compose.yaml`) |
| Health | Docker `HEALTHCHECK` calls `/actuator/health` |

## B. Maven (local development)

```bash
mvn spring-boot:run
# on another port:
mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=9090
```

Stop with `Ctrl+C`.

## C. Executable jar

```bash
mvn clean verify                                     # build + tests + coverage gate
java -jar target/author-history-0.0.1-SNAPSHOT.jar   # Ctrl+C to stop
```

---

## Check that it works

| URL | Expected |
|---|---|
| http://localhost:8080/actuator/health | `{"status":"UP",…}` |
| http://localhost:8080/swagger-ui.html | Interactive API docs: open **Get an author's history**, click **Try it out** |
| http://localhost:8080/api/v1/authors/coloneltcb/history | `200`, 15 strings (about text + 14 titles) |
| http://localhost:8080/api/v1/authors/WisNorCan/history | `200`, `["bayesian optimist","Switch from Chrome to Firefox"]` |
| http://localhost:8080/api/v1/authors/saintamh/history | `200`, 2 titles (empty `about` left out) |
| http://localhost:8080/api/v1/authors/ghost/history | `404`, `application/problem+json` |
| http://localhost:8080/api/v1/authors/%20/history | `400`, `application/problem+json` |

From a terminal:

```bash
curl -s localhost:8080/api/v1/authors/coloneltcb/history | python3 -m json.tool
curl -si localhost:8080/api/v1/authors/ghost/history
```

## Configuration

Settings live in `src/main/resources/application.yml`. Each one can be overridden with an
environment variable (in `compose.yaml`, `docker run -e …`, or your shell) or a `--property=value`
argument.

| Property | Environment variable | Default |
|---|---|---|
| `author-history.jsonmock.base-url` | `AUTHOR_HISTORY_JSONMOCK_BASE_URL` | `https://jsonmock.hackerrank.com` |
| `author-history.jsonmock.connect-timeout` | `AUTHOR_HISTORY_JSONMOCK_CONNECT_TIMEOUT` | `2s` |
| `author-history.jsonmock.read-timeout` | `AUTHOR_HISTORY_JSONMOCK_READ_TIMEOUT` | `5s` |
| `server.port` | `SERVER_PORT` | `8080` |

## Running the tests

```bash
mvn verify                 # 49 offline tests + JaCoCo gate; report: target/site/jacoco/index.html
mvn test -Plive            # smoke tests against the real jsonmock API
mvn test -Dtest=HistoryEntryResolverTest   # a single test class
```

## Troubleshooting

| Symptom | Cause / fix |
|---|---|
| `Port 8080 is already in use` / `bind: address already in use` | Stop whatever uses it (`lsof -i :8080`), or map another port: `"9090:8080"` in `compose.yaml`, or `--server.port=9090` |
| Every request returns `502` | The upstream can't be reached or is slow. Check internet access, or raise `AUTHOR_HISTORY_JSONMOCK_READ_TIMEOUT` |
| `release version 25 not supported` | Maven is using an older JDK. Point `JAVA_HOME` at Java 25, or use option A |
| `docker compose ps` shows `unhealthy` | Run `docker compose logs` and look for startup errors |
