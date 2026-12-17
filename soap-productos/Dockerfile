FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY api-clientes/pom.xml api-clientes/pom.xml
COPY api-planes/pom.xml api-planes/pom.xml
COPY soap-productos/pom.xml soap-productos/pom.xml
COPY soap-productos/src soap-productos/src
RUN mvn -B -pl soap-productos -am package -DskipTests
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN groupadd --system app && useradd --system --gid app app
COPY --from=build /build/soap-productos/target/soap-productos-1.0.0.jar /app/app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
