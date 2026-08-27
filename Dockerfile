FROM maven:3.9.9-eclipse-temurin-17 AS build

WORKDIR /workspace

COPY pom.xml ./
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B -DskipTests package

FROM eclipse-temurin:17-jre

WORKDIR /app

RUN addgroup --system enterprisehub && adduser --system --ingroup enterprisehub enterprisehub

COPY --from=build /workspace/target/enterprise-hub-0.0.1-SNAPSHOT.jar app.jar

USER enterprisehub

EXPOSE 8080

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
