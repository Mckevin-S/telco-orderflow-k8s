# syntax=docker/dockerfile:1.7
# Étape 1 : build Maven avec cache des dépendances
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn -B -q dependency:go-offline
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B -q package -DskipTests \
 && java -Djarmode=tools -jar target/order-service-*.jar extract --layers --launcher --destination /extracted

# Étape 2 : image d'exécution minimale, utilisateur non-root (compatible OpenShift : UID arbitraire, groupe 0)
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build --chown=1001:0 /extracted/dependencies/ ./
COPY --from=build --chown=1001:0 /extracted/spring-boot-loader/ ./
COPY --from=build --chown=1001:0 /extracted/snapshot-dependencies/ ./
COPY --from=build --chown=1001:0 /extracted/application/ ./
USER 1001
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"
EXPOSE 8080 8081
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
