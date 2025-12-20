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
# Define the application directory
WORKDIR /app

# Copy built JAR from the 'build' stage
# Adjust the jar file name if it differs from the artifact name defined in pom.xml
COPY --from=build /app/target/award-processor-service-0.0.1-SNAPSHOT.jar app.jar

# Environment variables Docker Compose will override
ENV SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/awarddb
ENV SPRING_KAFKA_BOOTSTRAP_SERVERS=kafka:29092

# Run the application
ENTRYPOINT ["java", "-jar", "app.jar"]