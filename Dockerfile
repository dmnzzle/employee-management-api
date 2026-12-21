FROM maven:3.9-eclipse-temurin-21 AS compilacion
WORKDIR /app
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src
RUN mvn -B package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
# Usuario sin privilegios y con UID fijo, para poder aplicar permisos de forma predecible.
RUN useradd --system --uid 10001 --no-create-home --shell /usr/sbin/nologin empleados
COPY --from=compilacion --chown=root:root --chmod=444 /app/target/employee-management-api.jar app.jar
USER 10001
EXPOSE 8082
# Si la memoria se agota, el proceso termina y Docker lo reinicia, en vez de quedar en un estado incierto.
ENTRYPOINT ["java", "-XX:+ExitOnOutOfMemoryError", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
