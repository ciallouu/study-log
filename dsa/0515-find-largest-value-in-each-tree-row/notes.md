# 515. 在每个树行中找最大值

https://leetcode.cn/problems/find-largest-value-in-each-tree-row/

## 思路：102 层序模板 + 每层取 max

```java
while (!queue.isEmpty()) {
    int size = queue.size();
    int max = Integer.MIN_VALUE;
    for (int i = 0; i < size; i++) {
        TreeNode node = queue.poll();
        max = Math.max(max, node.val);      // ① 层内更新
        if (node.left  != null) queue.offer(node.left);
        if (node.right != null) queue.offer(node.right);
    }
    res.add(max);                           // ② 层末才加
}
```

## 复杂度

| 时间 | 空间 |
|---|---|
| O(n) 每个节点进出队各一次 | O(w) 队列宽度，最坏 O(n) |

## 两条坑（都是"位置"问题，2026-12-18 自己踩的）

| 现象 | 原因 |
|---|---|
| 结果长度 = 节点数，不是层数 | `res.add(max)` 写进了 `for` 循环里 → 每处理一个节点加一次 |
| 结果全是大负数 `-2147483648` | 循环里**漏了** `max = Math.max(max, node.val)`，`max` 一直是初值 `Integer.MIN_VALUE` |

**记法**：`max` 在"层内"更新，`res.add` 在"层末"执行。

## 自测（7 组全过）

`[]`→`[]`、`[1]`→`[1]`、`[1,2,3]`→`[1,3]`、`[1,2,5,null,null,6,7]`→`[1,5,7]`、
`[-1,0,-2]`→`[-1,0]`、`[1,3,2,5,3,null,9]`→`[1,3,9]`、`[0,-1]`→`[0,-1]` —— **7/7 PASS**（`_临时/t515/T515.java`）。

## 相关题
- 102 层序遍历（同模板，收集每层 List）
- 199 右视图（同模板，每层只取最后一个）
- 637 层平均值（同模板，求和 ÷ size）