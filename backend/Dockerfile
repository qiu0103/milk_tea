# 构建上下文为仓库根目录（见 docker-compose.yml），以便打入 data/uploads 演示图
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY backend/pom.xml .
COPY backend/src ./src
RUN mvn -DskipTests package \
    && JAR=$(ls target/*.jar | grep -v '\.original$' | head -n1) \
    && cp "$JAR" /app/app.jar

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && mkdir -p /data/uploads /opt/milktea/seed-uploads
COPY --from=build /app/app.jar /app/app.jar
COPY data/uploads/ /opt/milktea/seed-uploads/
COPY backend/docker-entrypoint.sh /app/docker-entrypoint.sh
RUN chmod +x /app/docker-entrypoint.sh
EXPOSE 8080
ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0"
ENTRYPOINT ["/app/docker-entrypoint.sh"]
