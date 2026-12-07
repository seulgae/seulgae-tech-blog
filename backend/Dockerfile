# 빌드 컨텍스트는 저장소 루트입니다: docker build -f backend/Dockerfile .
FROM eclipse-temurin:17-jdk-alpine AS build
WORKDIR /build
COPY backend/gradlew backend/build.gradle backend/settings.gradle ./
COPY backend/gradle ./gradle
COPY backend/src ./src
RUN sh ./gradlew --no-daemon bootJar

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /build/build/libs/techblog.jar ./app.jar
USER 10001:10001
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
