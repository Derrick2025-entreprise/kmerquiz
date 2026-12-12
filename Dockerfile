# ---------- Étape 1 : construction ----------
FROM eclipse-temurin:17-jdk AS build
WORKDIR /app
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B dependency:go-offline
COPY config/ config/
COPY src/ src/
RUN ./mvnw -B package -DskipTests

# ---------- Étape 2 : exécution ----------
FROM eclipse-temurin:17-jre
RUN apt-get update && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && useradd --system --uid 1001 kmerquiz \
    && mkdir -p /app/logs && chown -R kmerquiz /app
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
USER kmerquiz
EXPOSE 8009
ENV SPRING_PROFILES_ACTIVE=prod \
    JAVA_OPTS="-XX:MaxRAMPercentage=75"
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
    CMD curl -fs http://localhost:8009/actuator/health || exit 1
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
