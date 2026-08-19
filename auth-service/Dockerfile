# Use an official lightweight Java runtime as a parent image
FROM eclipse-temurin:17-jdk-alpine

# Set the working directory inside the container
WORKDIR /app

# Copy the built jar file from the target directory into the container
COPY target/*.jar app.jar

# Expose the port (Note: change this if a specific service uses a different port, e.g., 8080 for gateway)
EXPOSE 8081

# Run the application jar
ENTRYPOINT ["java", "-jar", "app.jar"]