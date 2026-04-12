FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /app

COPY pom.xml ./
COPY src ./src
RUN mvn -q -DskipTests package

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN apk add --no-cache python3 py3-pip py3-setuptools \
    && python3 -m pip install --break-system-packages --no-cache-dir akshare
COPY --from=build /app/target/*.jar app.jar
COPY scripts ./scripts
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
