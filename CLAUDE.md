# 2048 AI 项目

## 构建与运行

```bash
# 编译
mvn compile

# 启动 GUI
mvn exec:java -Dexec.mainClass="com.game2048.App"

# 启动模拟服务器
mvn exec:java -Dexec.mainClass="com.game2048.App" -Dexec.args="--server"
```

## 模拟脚本

```bash
# 模拟 1 局（默认）
./simulate.sh

# 模拟 10 局
./simulate.sh 10

# 模拟 50 局
./simulate.sh 50
```

## 项目结构

```
core/   — 游戏引擎（Board, Direction, GameState）
ai/     — AI 算法（Bitboard 位棋盘, LookupTables 查表, Expectimax 搜索, Heuristic 评估）
ui/     — 界面（SwingUI 图形界面, ConsoleUI 控制台）
log/    — 日志回放（GameLogger 记录, GameReplay 播放）
```

## 当前 AI 特性

- 64-bit 位棋盘 + 65536 预计算行查表
- Expectimax 搜索，空格驱动深度（3/4/5）
- 直接映射置换表 O(1) + ThreadLocal 复用零 GC
- 根节点 4 方向并行搜索
- chanceNode 采样修正（除以 sampleCount）
