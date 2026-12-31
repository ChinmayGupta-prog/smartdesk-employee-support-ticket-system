FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline
COPY src src
RUN mvn package -DskipTests
# Unpack the jar, because Java can only prepare classes ahead of time from an unpacked app.
RUN java -Djarmode=tools -jar target/smartdesk-api-1.0.0.jar extract --destination /unpacked

FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
# Use up to half of the server's memory for data, and choose a quick start over top speed (helps small servers).
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=50 -XX:TieredStopAtLevel=1"
COPY --from=build /unpacked/ ./
# Start the app once during the build, without a database, and save the classes Java loaded in app.jsa.
# Later starts read that file instead of preparing every class again. The secret here is only for this step.
RUN java -XX:ArchiveClassesAtExit=app.jsa -Dspring.context.exit=onRefresh -jar smartdesk-api-1.0.0.jar \
      --app.jwt-secret=used-only-while-building-the-image-0123456789 \
      --app.upload-dir=/tmp/uploads \
      --spring.flyway.enabled=false \
      --spring.jpa.hibernate.ddl-auto=none \
      --spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect \
      --spring.jpa.properties.hibernate.boot.allow_jdbc_metadata_access=false
EXPOSE 8080
ENTRYPOINT ["java","-XX:SharedArchiveFile=app.jsa","-jar","smartdesk-api-1.0.0.jar"]
