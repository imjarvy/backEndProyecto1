# syntax=docker/dockerfile:1
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline

# No guardar las credenciales locales en capas ni en el JAR.
RUN --mount=type=bind,source=src,target=/source \
    cp -a /source ./src \
    && grep -q '^spring.datasource.password=' src/main/resources/application.properties \
    && grep -q '^security.jwt.secret=' src/main/resources/application.properties \
    && sed -i \
        -e 's|^spring.datasource.password=.*|spring.datasource.password=${SPRING_DATASOURCE_PASSWORD}|' \
        -e 's|^security.jwt.secret=.*|security.jwt.secret=${JWT_SECRET}|' \
        src/main/resources/application.properties \
    && mvn -B -ntp package -DskipTests

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

RUN apk add --no-cache wget \
    && addgroup -S app && adduser -S -G app app \
    && mkdir -p /app/uploads/profile-images \
    && chown -R app:app /app/uploads
COPY --from=build /app/target/ms_security-0.0.1-SNAPSHOT.jar /app/app.jar

USER app
EXPOSE 8181
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
