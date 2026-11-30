# Stage 1: Provide Maven binary without installing anything on the host
FROM maven:3.9.9-eclipse-temurin-21 AS maven-dist

# Stage 2: Build and verify on GraalVM Community JDK 21
FROM ghcr.io/graalvm/jdk-community:21 AS build
WORKDIR /app

COPY --from=maven-dist /usr/share/maven /usr/share/maven
ENV MAVEN_HOME=/usr/share/maven
ENV PATH="${MAVEN_HOME}/bin:${PATH}"

# Cache Maven dependencies before copying application sources
COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B test package

# Stage 3: Minimal GraalVM 21 runtime image
FROM ghcr.io/graalvm/jdk-community:21 AS runtime
WORKDIR /app

RUN useradd --create-home --shell /sbin/nologin polyglot
COPY --from=build /app/target/*.jar app.jar
RUN chown -R polyglot:polyglot /app
USER polyglot

EXPOSE 8080
ENTRYPOINT ["java", "-XX:+UseG1GC", "-Dpolyglot.engine.WarnInterpreterOnly=false", "-jar", "app.jar"]
