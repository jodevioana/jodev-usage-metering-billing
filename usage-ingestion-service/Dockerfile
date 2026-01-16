FROM maven:3.9.9-amazoncorretto-21 AS build
WORKDIR /workspace
COPY . .
RUN mvn -pl usage-ingestion-service -am -DskipTests package

FROM amazoncorretto:21
WORKDIR /app
COPY --from=build /workspace/usage-ingestion-service/target/usage-ingestion-service-0.1.0-SNAPSHOT.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
