FROM maven:3.9-eclipse-temurin-21 AS compilacion
WORKDIR /app
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src
RUN mvn -B package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system empleados
USER empleados
COPY --from=compilacion /app/target/employee-management-api.jar app.jar
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "app.jar"]
