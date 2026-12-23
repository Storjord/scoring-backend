# The image Omegon runs (#23). Built in CI on every pull request, and pushed to
# GHCR and deployed from main. Secrets come from the environment, never the image.

FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY . .
# The tests already ran in CI before this, and they need Docker, which isn't here.
RUN ./gradlew :app:bootJar --no-daemon --console=plain

FROM eclipse-temurin:21-jre
RUN useradd --system --no-create-home scoring
USER scoring
WORKDIR /app
COPY --from=build /src/app/build/libs/app.jar app.jar
# Omegon passes the port in PORT, which server.port reads.
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
