FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
COPY src ./src
RUN mvn -B verify
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /src/target/noughts-and-crosses-2.0.0.jar app.jar
ENV HOST=0.0.0.0 PORT=8080
EXPOSE 8080
USER 10001
ENTRYPOINT ["java","-jar","app.jar"]
