# Multi-stage offline-capable build for Medivista EHIS
FROM eclipse-temurin:17-jdk-alpine AS builder
WORKDIR /build
COPY pom.xml .
COPY src ./src
COPY fuzz ./fuzz
COPY .clusterfuzzlite ./.clusterfuzzlite
RUN apk add --no-cache bash maven \
    && mvn -B -q package -Dmaven.test.skip=true

FROM eclipse-temurin:17-jre-alpine
LABEL org.opencontainers.image.title="Medivista EHIS"
LABEL org.opencontainers.image.description="Enterprise Hospital Information System"
WORKDIR /app
COPY --from=builder /build/target/ehis-platform-*.jar app.jar
COPY src/main/resources/application-docker.yml ./config/application.yml
ENV JAVA_OPTS="-Xms512m -Xmx2g -Djava.security.egd=file:/dev/./urandom"
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --retries=3 \
  CMD wget -qO- http://localhost:8080/actuator/health || exit 1
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar --spring.config.additional-location=file:./config/"]
