# syntax=docker/dockerfile:1
# =====================================================================================
#  Image unique pour tous les microservices (contexte de build = dossier backend/)
#    docker build -t stationski/skier-service --build-arg MODULE=skier-service --build-arg PORT=8081 backend
#  L'étape "build" ne dépend pas de MODULE : elle est construite UNE seule fois et réutilisée
#  (cache Docker) par toutes les images. Le dépôt Maven (~/.m2) est conservé dans un cache BuildKit.
# =====================================================================================

# ---------- Étape 1 : compilation de tout le projet Maven multi-modules ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY . .
RUN --mount=type=cache,target=/root/.m2,sharing=locked \
    mvn -B -ntp -DskipTests -Djacoco.skip=true package

# ---------- Étape 2 : image d'exécution légère (JRE uniquement) ----------
FROM eclipse-temurin:17-jre-alpine
ARG MODULE
ARG PORT=8080
WORKDIR /app
RUN addgroup -S spring && adduser -S spring -G spring
COPY --from=build /workspace/${MODULE}/target/${MODULE}.jar app.jar
USER spring
EXPOSE ${PORT}
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC"
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
