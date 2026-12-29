# Image de l'API Illico (Spring Boot).
# Construite en deux étapes : la première compile avec le JDK, la seconde n'embarque que le JRE et le jar.
# Les tests ne sont pas relancés ici : ils tournent dans l'intégration continue avant toute fusion.

# --- Étape 1 : compilation ---------------------------------------------------
FROM eclipse-temurin:25-jdk AS compilation
WORKDIR /build

# Les dépendances d'abord : cette couche reste en cache tant que pom.xml ne change pas
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline

COPY src src
RUN ./mvnw -B -q -DskipTests package \
    && cp target/*.jar illico.jar

# --- Étape 2 : exécution -----------------------------------------------------
FROM eclipse-temurin:25-jre
WORKDIR /app

# L'application ne tourne pas en root
RUN groupadd --system illico && useradd --system --gid illico --no-create-home illico
COPY --from=compilation --chown=illico:illico /build/illico.jar illico.jar
USER illico

EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/illico.jar"]
