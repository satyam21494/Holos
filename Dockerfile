FROM docker.io/library/node:22-bookworm-slim AS frontend
WORKDIR /workspace
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY console/package.json console/package-lock.json ./console/
RUN npm --prefix console ci --no-audit --no-fund
COPY web ./web
COPY console ./console
RUN npm run build:web && npm --prefix console run build

FROM docker.io/library/maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
COPY proto ./proto
COPY src ./src
COPY --from=frontend /workspace/src/main/resources/static/assets ./src/main/resources/static/assets
RUN --mount=type=cache,target=/root/.m2 mvn -B -DskipTests -Dfrontend.skip=true package

FROM docker.io/library/eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
COPY --from=build /workspace/target/holos-*.jar /app/holos.jar
USER app
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=3s --start-period=40s --retries=3 \
  CMD wget -qO- "http://127.0.0.1:${MANAGEMENT_PORT:-${PORT:-8080}}/actuator/health/readiness" | grep -q '"status":"UP"' || exit 1
ENTRYPOINT ["java", "-XX:+ExitOnOutOfMemoryError", "-jar", "/app/holos.jar"]
