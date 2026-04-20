FROM maven:3.9.6-eclipse-temurin-17

WORKDIR /app

COPY . .

RUN mvn package

CMD ["java", "-jar", "target/activitybot-1.0-SNAPSHOT.jar"]
