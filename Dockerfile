FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app

# Copy pom.xml and download dependencies
COPY pom.xml .
RUN apk add --no-cache maven && \
    mvn dependency:go-offline -B

# Copy source code and build
COPY src ./src
RUN mvn clean package -DskipTests -B

# Runtime stage
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Install native libraries
RUN apk add --no-cache libc6-compat

# Copy the built jar
COPY --from=build /app/target/*.jar app.jar

# Copy native libraries
COPY --from=build /app/unicore_ffi ./unicore_ffi

# Set library path
ENV LD_LIBRARY_PATH=/app/unicore_ffi/x86_64-linux:$LD_LIBRARY_PATH

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]