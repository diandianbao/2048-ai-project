#!/bin/bash
# 权重自动寻优 — 测试多组参数，每组跑 N 局，输出汇总
set -e
N=${1:-3}  # 每组跑几局
PROJECT="$(cd "$(dirname "$0")" && pwd)"

compile() {
    (cd "$PROJECT" && mvn -q compile)
}

run() {
    local empty=$1 row=$2 col=$3 corner=$4
    cat > /tmp/TuneSim.java << 'JAVA'
import com.game2048.SimulationRunner;
import com.game2048.ai.Heuristic;
public class TuneSim {
    public static void main(String[] args) {
        int games = Integer.parseInt(args[0]);
        Heuristic.W_EMPTY  = Double.parseDouble(args[1]);
        Heuristic.W_ROW    = Double.parseDouble(args[2]);
        Heuristic.W_COL    = Double.parseDouble(args[3]);
        Heuristic.W_CORNER = Double.parseDouble(args[4]);
        SimulationRunner.BatchResult r = SimulationRunner.runBatch(games);
        System.out.printf("min=%d max=%d avg=%.0f%n", r.min, r.max, r.avg);
    }
}
JAVA
    (cd "$PROJECT" && javac -cp target/classes /tmp/TuneSim.java -d /tmp \
        && java -cp target/classes:/tmp TuneSim "$N" "$empty" "$row" "$col" "$corner" 2>&1)
}

echo "=== 权重寻优 ($N 局/组) ==="
echo ""

compile

# 测试单参数变化
echo "--- 测试 W_EMPTY ---"
for e in 20 30 40; do
    echo -n "  EMPTY=$e ROW=12 COL=12 CORNER=20 → "
    run $e 12 12 20
done

echo "--- 测试 W_ROW ---"
for r in 8 12 16; do
    echo -n "  EMPTY=30 ROW=$r COL=12 CORNER=20 → "
    run 30 $r 12 20
done

echo "--- 测试 W_COL ---"
for c in 8 12 16; do
    echo -n "  EMPTY=30 ROW=12 COL=$c CORNER=20 → "
    run 30 12 $c 20
done

echo "--- 测试 W_CORNER ---"
for k in 15 20 25 30; do
    echo -n "  EMPTY=30 ROW=12 COL=12 CORNER=$k → "
    run 30 12 12 $k
done

echo ""
echo "=== 完成 ==="