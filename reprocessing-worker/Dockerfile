FROM amazoncorretto:21
WORKDIR /app
COPY reprocessing-worker/target/reprocessing-worker-0.1.0-SNAPSHOT.jar app.jar
EXPOSE 8083
ENTRYPOINT ["java","-jar","/app/app.jar"]
