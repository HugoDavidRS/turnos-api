# syntax=docker/dockerfile:1

# ---- 1. Compilar ----------------------------------------------------------
FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
# Primero solo el pom y el wrapper: la capa de dependencias se reutiliza
# mientras no cambie el pom.
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -ntp dependency:go-offline
COPY src/ src/
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -ntp package -DskipTests \
    && java -Djarmode=tools -jar target/turnos-api-*.jar extract --layers --launcher --destination /app

# ---- 2. Ejecutar ----------------------------------------------------------
FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S turnos && adduser -S turnos -G turnos
WORKDIR /app
# Capas de Spring Boot de la menos a la más cambiante: una nueva versión
# del código solo reemplaza la última capa.
COPY --from=build /app/dependencies/ ./
COPY --from=build /app/spring-boot-loader/ ./
COPY --from=build /app/snapshot-dependencies/ ./
COPY --from=build /app/application/ ./
USER turnos
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
HEALTHCHECK --interval=15s --timeout=3s --start-period=40s --retries=3 \
    CMD wget -qO- http://localhost:8080/actuator/health/readiness | grep -q UP || exit 1
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
