#!/bin/sh
# ============================================================================
# StanAutoCard 单容器启动入口脚本
# 负责初始化持久化目录、启动双端口隔离 Nginx 并托管 Spring Boot 主进程优雅退出
# ============================================================================
set -eu

# 确保宿主机挂载卷下的 SQLite WAL 数据目录与滚动日志目录已创建
mkdir -p /app/data/sqlite /app/data/logs /run/nginx

export SERVER_PORT="${SERVER_PORT:-18080}"
export ENFORCE_GATEWAY_ZONE="${ENFORCE_GATEWAY_ZONE:-true}"
export STAN_DB_PATH="${STAN_DB_PATH:-/app/data/sqlite/stan_autocard.db}"
export STAN_LOG_FILE="${STAN_LOG_FILE:-/app/data/logs/stan-auto-card.log}"

# 校验 Nginx 配置语法并启动守护进程
nginx -t
nginx

# 捕获停止信号，优雅终止 Java 进程使 SQLite WAL 安全刷盘落库
java_pid=""
cleanup() {
    if [ -n "$java_pid" ] && kill -0 "$java_pid" 2>/dev/null; then
        kill -TERM "$java_pid" 2>/dev/null || true
        wait "$java_pid" 2>/dev/null || true
    fi
    nginx -s quit 2>/dev/null || true
    exit 0
}
trap cleanup INT TERM

# 启动 Spring Boot 后端服务
# shellcheck disable=SC2086
java ${JAVA_OPTS:--Xms64m -Xmx256m} -jar /app/app.jar &
java_pid="$!"

wait "$java_pid"
