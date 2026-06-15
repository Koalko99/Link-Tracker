ARG MODULE

FROM eclipse-temurin:25-jre-alpine
ARG MODULE
WORKDIR /app
RUN apk add --no-cache gcompat libstdc++
COPY ${MODULE}/target/${MODULE}-0.0.1.jar /app/app.jar
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
