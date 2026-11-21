
FROM maven:3.9.6-eclipse-temurin-21-alpine AS builder

WORKDIR /app


COPY pom.xml .
RUN mvn dependency:go-offline -B


COPY src ./src
RUN mvn clean package -DskipTests


FROM eclipse-temurin:21-jre-alpine AS runner

WORKDIR /app


RUN addgroup -S spring && adduser -S spring -G spring


COPY --from=builder /app/target/myapppdt-0.0.1-SNAPSHOT.jar app.jar

RUN chown -R spring:spring /app


USER spring:spring

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
