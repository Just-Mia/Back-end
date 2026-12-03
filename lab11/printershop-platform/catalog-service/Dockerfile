FROM eclipse-temurin:21-jre

WORKDIR /app
COPY target/*.jar app.jar

RUN useradd --system --no-create-home spring
USER spring

EXPOSE 8085 9085
ENTRYPOINT ["java", "-jar", "app.jar"]
