# 3. 无重复字符的最长子串

https://leetcode.cn/problems/longest-substring-without-repeating-characters/

## 思路：滑动窗口 + 记录字符最后出现位置

窗口 `[left, right]` 内保证无重复。`right` 每轮右移一格，把新字符加进来：

- 如果这个字符**上次出现的位置还在窗口内**（`lastPos.get(c) >= left`），说明窗口里有重复，
  `left` 跳到「上次位置 + 1」，把重复的那个字符甩出去；
- 否则 `left` 不动。

关键条件：`>= left`。如果漏了，`left` 会往回退（比如 `abba`）。

## 为什么 `maxLen++` 不对

`maxLen` 是**历史最长**，不是"当前窗口长度"。窗口长度 = `right - left + 1`，
而且 `left` 会跳、窗口会缩，长度**不是单调递增**的。

实测对照（第一版 vs 正确版）：

| 输入 | 期望 | 第一版(maxLen++) | 正确版 |
|---|---|---|---|
| abcabcbb | 3 | **8** | 3 |
| bbbbb | 1 | **5** | 1 |
| pwwkew | 3 | **6** | 3 |
| abba | 2 | **4** | 2 |
| dvdf | 3 | **4** | 3 |
| "" | 0 | 0 | 0 |
| a | 1 | 1 | 1 |

`abba` 那行最能说明问题：`right=2` 时 `left` 跳到 2，窗口从 3 缩回 2，`maxLen++` 会把"缩小"也当增长。

## 复杂度

- 时间 O(n)：`right` 走 n 步，`left` 只增不减，每个字符最多进出窗口一次
- 空间 O(min(n, 字符集))：HashMap 最多存字符集大小（ASCII 128 / 小写字母 26）

## 和 209 的关系

209 是"和 ≥ target 的最短子数组"（窗口按和扩缩），这题是"无重复的最长子串"（窗口按重复扩缩）。
同一个双指针骨架，**移动左指针的条件不同**：
- 209：窗口和 ≥ target → 缩短
- 3：新字符上次出现还在窗口内 → 跳到上次位置 + 1

## 坑

1. `lastPos.get(c)` 直接拆箱会 NPE → 必须 `containsKey` 判空（或 `Integer p = lastPos.get(c); p != null`）。
2. `maxLen++` 不是窗口长度 → `Math.max(maxLen, right - left + 1)`。
3. `left` 要取 `Math.max(left, lastPos.get(c) + 1)` 吗？—— 因为前面有 `>= left` 判断，所以不需要；但如果漏了判断就要取 max。