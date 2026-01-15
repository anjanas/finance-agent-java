FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

# Copy pom.xml and download dependencies
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy source code and build
COPY src ./src
RUN mvn clean package -DskipTests

# Runtime stage
FROM eclipse-temurin:21-jre-alpine

RUN addgroup -S agent && adduser -S agent -G agent
USER agent
WORKDIR /home/agent

# Copy the built JAR
COPY --from=build /app/target/*.jar app.jar

# Expose A2A port
EXPOSE 9019

# Set entrypoint
ENTRYPOINT ["java", "-jar", "app.jar"]

# Default arguments
CMD ["--host", "0.0.0.0", "--port", "9019"]
