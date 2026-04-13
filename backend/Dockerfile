FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN apk add --no-cache python3 py3-pip py3-setuptools \
    && python3 -m pip install --break-system-packages --no-cache-dir akshare
COPY target/*.jar app.jar
COPY scripts ./scripts
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
