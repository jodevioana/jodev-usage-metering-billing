FROM maven:3.9.9-amazoncorretto-21 AS build
WORKDIR /workspace
COPY . .
RUN mvn -pl invoice-service -am -DskipTests package

FROM amazoncorretto:21
WORKDIR /app
COPY --from=build /workspace/invoice-service/target/invoice-service-0.1.0-SNAPSHOT.jar app.jar
EXPOSE 8082
ENTRYPOINT ["java","-jar","/app/app.jar"]
