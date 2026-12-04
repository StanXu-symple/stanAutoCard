# ============================================================================
# StanAutoCard 多阶段生产构建 Dockerfile
# 阶段 1：Node 22 编译极简主义 Vue 3 前端静态产物
# 阶段 2：Maven + JDK 17 编译打包多模块 Spring Boot 3 后端
# 阶段 3：JRE 17 + Nginx 双端口物理隔离单容器生产运行镜像
# ============================================================================

# -------------------- 阶段 1：构建前端 --------------------
FROM node:22-alpine AS frontend-builder
WORKDIR /build/frontend
COPY frontend/package.json ./
RUN npm install --no-audit --no-fund
COPY frontend/ ./
RUN npm run build

# -------------------- 阶段 2：构建多模块后端 --------------------
FROM maven:3.9.9-eclipse-temurin-17 AS backend-builder
WORKDIR /build/backend
COPY pom.xml ./
COPY agent-common/pom.xml agent-common/pom.xml
COPY gemini-agent/pom.xml gemini-agent/pom.xml
COPY gpt-agent/pom.xml gpt-agent/pom.xml
COPY auto-card-server/pom.xml auto-card-server/pom.xml
RUN mvn -B dependency:go-offline

COPY agent-common/src agent-common/src
COPY gemini-agent/src gemini-agent/src
COPY gpt-agent/src gpt-agent/src
COPY auto-card-server/src auto-card-server/src
RUN mvn -B clean package -DskipTests

# -------------------- 阶段 3：生产运行镜像 --------------------
FROM eclipse-temurin:17-jre-jammy AS runtime
LABEL org.opencontainers.image.title="StanAutoCard" \
      org.opencontainers.image.description="卡密自动核销与多业务模块化 AI 代充门户系统（单容器双端口物理隔离）" \
      org.opencontainers.image.source="https://github.com/StanXu-symple/stanAutoCard"

ENV TZ=Asia/Shanghai \
    JAVA_OPTS="-Xms64m -Xmx256m" \
    ENFORCE_GATEWAY_ZONE="true"

RUN apt-get update \
    && apt-get install -y --no-install-recommends nginx curl ca-certificates tzdata \
    && rm -rf /var/lib/apt/lists/* \
    && rm -f /etc/nginx/sites-enabled/default

WORKDIR /app

# 分别复制前后台完全物理隔离的静态产物、双端口 Nginx 配置、后端可执行 JAR 与启动入口脚本
COPY --from=frontend-builder /build/frontend/dist/portal /usr/share/nginx/html/portal
COPY --from=frontend-builder /build/frontend/dist/admin /usr/share/nginx/html/admin
COPY docker/nginx.conf /etc/nginx/nginx.conf
COPY --from=backend-builder /build/backend/auto-card-server/target/auto-card-server-*.jar /app/app.jar
COPY docker/entrypoint.sh /app/entrypoint.sh

RUN chmod +x /app/entrypoint.sh && mkdir -p /app/data/sqlite /app/data/logs

# 暴露双端口：8080（公共门户与自助代充）、8081（管理后台与异步回调）
EXPOSE 8080 8081
VOLUME ["/app/data"]

HEALTHCHECK --interval=30s --timeout=5s --start-period=20s --retries=3 \
    CMD curl -fsS http://127.0.0.1:8080/api/health || exit 1

ENTRYPOINT ["/app/entrypoint.sh"]
