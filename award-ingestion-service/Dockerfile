# Build the JAR
FROM eclipse-temurin:17-jdk-focal AS build
WORKDIR /app
COPY mvnw .
COPY .mvn .mvn
COPY pom.xml .
COPY src src

# Package the application
RUN ./mvnw clean package -DskipTests

# Create the final image
FROM eclipse-temurin:17-jre-focal
WORKDIR /app

# Copy built JAR from the 'build' stage
# Ensure the JAR name matches your project's artifact name
COPY --from=build /app/target/award-ingestion-service-0.0.1-SNAPSHOT.jar app.jar

# Environment variables Docker Compose will override
ENV SPRING_KAFKA_BOOTSTRAP_SERVERS=kafka:29092
ENV SPRING_SCHEDULING_ENABLED=true 

# Run the application
ENTRYPOINT ["java", "-jar", "app.jar"]