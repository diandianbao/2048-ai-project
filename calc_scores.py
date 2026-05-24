import json
import os
import glob

SIZE = 4

def rotate_for_merge(grid, direction):
    """Rotate grid so merge direction becomes LEFT."""
    result = [[0]*SIZE for _ in range(SIZE)]
    for r in range(SIZE):
        for c in range(SIZE):
            if direction == 'LEFT':
                result[r][c] = grid[r][c]
            elif direction == 'RIGHT':
                result[r][c] = grid[r][SIZE - 1 - c]
            elif direction == 'UP':
                result[r][c] = grid[c][r]
            elif direction == 'DOWN':
                result[r][c] = grid[SIZE - 1 - c][r]
    return result

def rotate_back(rotated, direction):
    """Inverse of rotate_for_merge."""
    result = [[0]*SIZE for _ in range(SIZE)]
    for r in range(SIZE):
        for c in range(SIZE):
            if direction == 'LEFT':
                result[r][c] = rotated[r][c]
            elif direction == 'RIGHT':
                result[r][c] = rotated[r][SIZE - 1 - c]
            elif direction == 'UP':
                result[r][c] = rotated[c][r]
            elif direction == 'DOWN':
                result[r][c] = rotated[c][SIZE - 1 - r]
    return result

def merge_left(g):
    """Merge tiles leftward in-place. Returns score gained."""
    score = 0
    for r in range(SIZE):
        merged = [0] * SIZE
        just_merged = [False] * SIZE
        pos = 0
        for c in range(SIZE):
            if g[r][c] == 0:
                continue
            if pos > 0 and merged[pos - 1] == g[r][c] and not just_merged[pos - 1]:
                merged[pos - 1] *= 2
                score += merged[pos - 1]
                just_merged[pos - 1] = True
            else:
                merged[pos] = g[r][c]
                pos += 1
        g[r] = merged
    return score

def move(grid, direction):
    """Execute a move on the grid. Returns score gained and updates grid in-place."""
    rotated = rotate_for_merge(grid, direction)
    score = merge_left(rotated)
    restored = rotate_back(rotated, direction)
    for r in range(SIZE):
        grid[r] = restored[r][:]
    return score

def simulate_log(log_path):
    """Simulate a game from a log file. Returns (final_score, max_tile, move_count)."""
    with open(log_path) as f:
        lines = [line.strip() for line in f if line.strip()]

    if not lines:
        return 0, 0, 0

    first = json.loads(lines[0])
    if 'init' in first:
        grid = first['init']
    else:
        grid = [[0]*SIZE for _ in range(SIZE)]

    score = 0
    move_count = 0

    for line in lines[1:]:
        step = json.loads(line)
        direction = step['dir']
        r, c, val = step['r'], step['c'], step['val']

        # Execute the move
        score += move(grid, direction)

        # Place the new tile
        grid[r][c] = val
        move_count += 1

    max_tile = max(max(row) for row in grid)
    return score, max_tile, move_count

logs_dir = '/Users/looboo/myprojects/k2/2048-ai-project/logs'
log_files = sorted(glob.glob(os.path.join(logs_dir, 'game_*.log')))

results = []
for log_path in log_files:
    fname = os.path.basename(log_path)
    try:
        score, max_tile, moves = simulate_log(log_path)
        results.append((score, max_tile, moves, fname))
    except Exception as e:
        print(f"Error processing {fname}: {e}")

results.sort(key=lambda x: x[0], reverse=True)

print(f"{'Score':>10} {'MaxTile':>10} {'Moves':>8}  File")
print("-" * 60)
for score, max_tile, moves, fname in results[:20]:
    print(f"{score:>10,} {max_tile:>10,} {moves:>8}  {fname}")

if results:
    best = results[0]
    print(f"\n最高分: {best[0]:,}  最大块: {best[1]}  步数: {best[2]}  文件: {best[3]}")
    avg_score = sum(r[0] for r in results) / len(results)
    print(f"总局数: {len(results)}  平均分: {avg_score:,.0f}")
