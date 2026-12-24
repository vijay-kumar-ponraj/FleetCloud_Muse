# syntax=docker/dockerfile:1

FROM eclipse-temurin:25.0.5.1_2-jdk-noble AS build
WORKDIR /workspace

# The build files come first, so that a change to the sources reuses the dependency layer.
COPY gradlew settings.gradle.kts ./
COPY gradle gradle
COPY buildSrc buildSrc
COPY common/build.gradle.kts common/
COPY a/build.gradle.kts a/
COPY b/build.gradle.kts b/
COPY c/build.gradle.kts c/
COPY app/build.gradle.kts app/
RUN --mount=type=cache,target=/root/.gradle ./gradlew --no-daemon :app:dependencies --configuration runtimeClasspath

COPY common/src common/src
COPY a/src a/src
COPY b/src b/src
COPY c/src c/src
COPY app/src app/src
# Add the source folder of a task module here when it gets sources.
RUN --mount=type=cache,target=/root/.gradle ./gradlew --no-daemon --build-cache :app:bootJar
# Split the jar, so that the parts that rarely change get their own image layers.
RUN java -Djarmode=tools -jar app/build/libs/app.jar extract --layers --destination /layers

FROM eclipse-temurin:25.0.5.1_2-jre-noble
RUN useradd --system --uid 10001 --no-create-home fleet
WORKDIR /app
# The log file is written here. A new volume takes over this owner.
RUN mkdir logs && chown fleet logs
# Ordered from the least to the most often changed. A code change replaces only the last layer.
COPY --from=build /layers/dependencies/ ./
COPY --from=build /layers/spring-boot-loader/ ./
COPY --from=build /layers/snapshot-dependencies/ ./
COPY --from=build /layers/application/ ./
USER fleet
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
