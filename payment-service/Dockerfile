FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY legacyloop-common/pom.xml legacyloop-common/pom.xml
COPY eureka-server/pom.xml eureka-server/pom.xml
COPY config-server/pom.xml config-server/pom.xml
COPY api-gateway/pom.xml api-gateway/pom.xml
COPY auth-service/pom.xml auth-service/pom.xml
COPY core-service/pom.xml core-service/pom.xml
COPY feed-service/pom.xml feed-service/pom.xml
COPY payment-service/pom.xml payment-service/pom.xml
RUN mvn -q -pl payment-service -am dependency:go-offline
COPY legacyloop-common legacyloop-common
COPY payment-service payment-service
RUN mvn -q -pl payment-service -am clean package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
COPY --from=build /build/payment-service/target/*.jar app.jar
RUN mkdir -p /app/logs && chown -R app:app /app
USER app
EXPOSE 8084
ENV JAVA_OPTS="-Xms192m -Xmx384m"
HEALTHCHECK --interval=15s --timeout=5s --start-period=90s --retries=5 \
  CMD wget -qO- http://localhost:8084/actuator/health | grep -q UP || exit 1
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]

