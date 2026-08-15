FROM eclipse-temurin:21-jre-alpine

WORKDIR /app
COPY target/*.jar app.jar

EXPOSE 8080

ENV SPRING_PROFILES_ACTIVE=prod \
    DB_URL=jdbc:mysql://mysql:3306/mini_mall?useUnicode=true&characterEncoding=utf-8&serverTimezone=Asia/Shanghai \
    DB_USERNAME=root \
    DB_PASSWORD=root123 \
    REDIS_HOST=redis \
    REDIS_PORT=6379 \
    REDIS_PASSWORD= \
    JWT_SECRET=change-me-to-a-random-64-char-string \
    APP_CORS_ALLOWED_ORIGINS=http://localhost:3000,http://localhost:3001

ENTRYPOINT ["java", "-jar", "app.jar"]
