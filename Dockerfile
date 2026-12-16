# syntax=docker/dockerfile:1

# ---------- Build stage: compile, run the offline test suite + coverage gate, package ----------
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /workspace

# Resolve dependencies first so they are cached until pom.xml changes
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn -B -q dependency:go-offline

COPY src ./src
# Set SKIP_TESTS=true for a faster image build (tests still run in CI via `mvn verify`)
ARG SKIP_TESTS=false
RUN --mount=type=cache,target=/root/.m2 \
    if [ "$SKIP_TESTS" = "true" ]; then mvn -B -q package -DskipTests -Djacoco.skip=true; \
    else mvn -B -q verify; fi

# Split the fat jar into layers (dependencies change rarely, application code often)
RUN java -Djarmode=tools -jar target/author-history-*.jar extract --layers --launcher --destination extracted

# ---------- Runtime stage: JRE only, non-root ----------
FROM eclipse-temurin:25-jre AS runtime

# curl is used only by the HEALTHCHECK (the base image ships without curl/wget)
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system app && useradd --system --gid app --no-create-home app
WORKDIR /app

COPY --from=build /workspace/extracted/dependencies/ ./
COPY --from=build /workspace/extracted/spring-boot-loader/ ./
COPY --from=build /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build /workspace/extracted/application/ ./

USER app
EXPOSE 8080

# Size the heap from the container memory limit
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"

HEALTHCHECK --interval=15s --timeout=3s --start-period=20s --retries=3 \
    CMD curl -fsS http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
