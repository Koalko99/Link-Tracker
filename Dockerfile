ARG MODULE

FROM eclipse-temurin:25-jdk-alpine AS build
ARG MODULE
WORKDIR /workspace
COPY . .
RUN apk add --no-cache gcompat libstdc++ \
    && chmod +x mvnw \
    && ./mvnw -pl "${MODULE}" -am package -DskipTests=true

FROM eclipse-temurin:25-jre-alpine
ARG MODULE
WORKDIR /app
RUN apk add --no-cache gcompat libstdc++
COPY --from=build /workspace/${MODULE}/target/${MODULE}-0.0.1.jar /app/app.jar
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
