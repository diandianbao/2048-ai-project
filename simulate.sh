#!/bin/bash
# 2048 AI 模拟脚本 — 通过 HTTP 接口批量运行游戏并汇总结果
#
# 用法:
#   ./simulate.sh 10        # 模拟 10 局
#   ./simulate.sh 50        # 模拟 50 局
#   ./simulate.sh           # 默认 10 局

set -e

PORT=8765
COUNT=${1:-1}
PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"

# 启动服务器（如果未运行）
start_server() {
    if curl -s "http://localhost:$PORT/ping" > /dev/null 2>&1; then
        return 0
    fi
    echo "启动模拟服务器..."
    cd "$PROJECT_DIR"
    mvn -q compile exec:java -Dexec.mainClass="com.game2048.App" -Dexec.args="--server $PORT" &
    SERVER_PID=$!
    # 等待服务器就绪
    for i in $(seq 1 30); do
        if curl -s "http://localhost:$PORT/ping" > /dev/null 2>&1; then
            echo "服务器就绪 (PID=$SERVER_PID)"
            return 0
        fi
        sleep 1
    done
    echo "服务器启动失败"
    exit 1
}

# 发送模拟请求
run_simulation() {
    echo "正在模拟 $COUNT 局..."
    curl -s -X POST "http://localhost:$PORT/simulate" \
        -H "Content-Type: application/json" \
        -d "{\"games\": $COUNT}" | python3 -m json.tool 2>/dev/null || \
    curl -s -X POST "http://localhost:$PORT/simulate" \
        -H "Content-Type: application/json" \
        -d "{\"games\": $COUNT}"
}

start_server
run_simulation

echo ""
echo "服务器保持运行，可再次调用。停止: kill $SERVER_PID"
